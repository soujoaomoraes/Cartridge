/*
 *     Copyright (C) 2026  Cartridge (soujoaomoraes)
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

// Teste do jogo com amigos (netplay.cpp) sem emulador: cada "aparelho" roda um jogo falso cujo
// estado mistura os botões de todos os jogadores a cada quadro. Se a partida estiver certa, todos
// os aparelhos têm o mesmo estado em cada quadro. Roda no workflow libretrodroid.yml.

#include "netplay.h"

#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <functional>
#include <random>

using namespace libretrodroid;

namespace {

int failures = 0;

void check(bool condition, const char* what) {
    printf("%s %s\n", condition ? "ok  " : "FALHOU", what);
    if (!condition) failures++;
}

struct Device {
    explicit Device(uint32_t seed, int8_t sramValue) : rng(seed), sram(16, sramValue) {
        core.serialize = [this] {
            std::vector<int8_t> data(sizeof(state));
            memcpy(data.data(), &state, sizeof(state));
            return data;
        };
        core.unserialize = [this](const std::vector<int8_t>& data) {
            if (data.size() != sizeof(state)) return false;
            memcpy(&state, data.data(), sizeof(state));
            return true;
        };
        core.readSram = [this] { return sram; };
        core.writeSram = [this](const std::vector<int8_t>& data) { sram = data; };
        core.ramHash = [this] { return state; };
        core.sampleLocal = [this] {
            NetplayPad pad;
            pad.buttons = static_cast<uint16_t>(rng());
            for (auto& axis : pad.analog) axis = static_cast<int16_t>(rng());
            return pad;
        };
    }

    void start() {
        running = true;
        thread = std::thread([this] { loop(); });
    }

    void finish() {
        running = false;
        if (thread.joinable()) thread.join();
        netplay.stop();
    }

    void loop() {
        while (running) {
            if (corrupt.exchange(false)) state ^= 1;
            if (netplay.beforeFrame(core)) {
                bool synced = netplay.overridesInput();
                int16_t inputs[4][6] = {};
                for (unsigned port = 0; port < 4; port++) {
                    if (!synced && port > 0) continue;
                    for (unsigned id = 0; id < 16; id++) {
                        inputs[port][0] |= static_cast<int16_t>(netplay.inputState(port, 1, 0, id) << id);
                    }
                    for (unsigned axis = 0; axis < 4; axis++) {
                        inputs[port][1 + axis] = netplay.inputState(port, 5, axis / 2, axis % 2);
                    }
                }
                state = Netplay::hash(inputs, sizeof(inputs), state) ^ static_cast<uint8_t>(sram[0]);
                netplay.afterFrame(core);
                if (synced) {
                    std::lock_guard<std::mutex> lock(logMutex);
                    log[netplay.info().frame] = state;
                }
            }
            std::this_thread::sleep_for(std::chrono::milliseconds(1));
        }
    }

    std::map<uint32_t, uint64_t> snapshot() {
        std::lock_guard<std::mutex> lock(logMutex);
        return log;
    }

    Netplay netplay;
    Netplay::Core core;
    std::mt19937 rng;
    std::vector<int8_t> sram;
    uint64_t state = 0;
    std::atomic<bool> running { false };
    std::atomic<bool> corrupt { false };
    std::thread thread;
    std::mutex logMutex;
    std::map<uint32_t, uint64_t> log;
};

// Quadros em comum entre dois aparelhos, e se algum deles diverge.
int compare(Device& a, Device& b, bool& same) {
    auto left = a.snapshot();
    auto right = b.snapshot();
    int common = 0;
    same = true;
    for (auto& [frame, value] : right) {
        auto found = left.find(frame);
        if (found == left.end()) continue;
        common++;
        if (found->second != value) {
            if (same) printf("     diferença no quadro %u\n", frame);
            same = false;
        }
    }
    return common;
}

void sleepMs(int ms) {
    std::this_thread::sleep_for(std::chrono::milliseconds(ms));
}

bool waitFor(const std::function<bool()>& condition, int ms) {
    for (int waited = 0; waited < ms; waited += 20) {
        if (condition()) return true;
        sleepMs(20);
    }
    return condition();
}

}

int main() {
    std::random_device random;
    int port = 40000 + static_cast<int>(random() % 20000);
    const std::string game = "md/Streets of Rage 3 (USA)";

    // A margem sai da ida e volta pela rede: rede de casa (até ~11 ms) fica na mínima.
    check(Netplay::delayFor(0) == Netplay::MIN_DELAY, "sem atraso de rede, a margem mínima");
    check(Netplay::delayFor(11) == 2, "rede de casa (11 ms): 2 quadros");
    check(Netplay::delayFor(30) == 4, "rede lenta (30 ms): 4 quadros");
    check(Netplay::delayFor(1000) == Netplay::MAX_DELAY, "rede muito lenta: a margem máxima");

    Device host(1, 7), first(2, 1), second(3, 2), late(4, 3), wrong(5, 4), extra(6, 5);

    host.netplay.host(port, game);
    host.start();
    sleepMs(200);
    check(host.netplay.info().phase == Netplay::WAITING, "o dono espera jogando sozinho");

    first.netplay.join("127.0.0.1", port, game);
    second.netplay.join("127.0.0.1", port, game);
    first.start();
    second.start();
    check(waitFor([&] { return host.netplay.info().players == 3; }, 5000), "dois convidados entraram");
    check(waitFor([&] { return first.netplay.info().phase == Netplay::RUNNING; }, 5000), "o convidado está jogando");
    check(first.sram == host.sram, "o convidado recebeu o save do dono");
    check(host.netplay.info().delay == Netplay::MIN_DELAY, "na mesma máquina, o dono usa a margem mínima");
    check(first.netplay.info().delay == host.netplay.info().delay, "o convidado usa a margem do dono");
    sleepMs(1500);

    late.netplay.join("127.0.0.1", port, game);
    late.start();
    check(waitFor([&] { return host.netplay.info().players == 4; }, 5000), "o terceiro entrou no meio do jogo");
    check(waitFor([&] { return late.netplay.info().player == 3; }, 5000), "o terceiro é o jogador 4");
    sleepMs(1500);

    wrong.netplay.join("127.0.0.1", port, "md/Outro jogo");
    wrong.start();
    check(waitFor([&] { return wrong.netplay.info().error == Netplay::DIFFERENT_GAME; }, 5000), "quem tem outro jogo é recusado");

    extra.netplay.join("127.0.0.1", port, game);
    extra.start();
    check(waitFor([&] { return extra.netplay.info().error == Netplay::FULL; }, 5000), "a partida cheia recusa o quinto");

    second.finish();
    check(waitFor([&] { return host.netplay.info().players == 3; }, 5000), "o dono percebe quem saiu");
    auto beforeLeave = host.snapshot().size();
    sleepMs(1500);
    check(host.snapshot().size() > beforeLeave + 300, "a partida segue depois que um sai");

    bool same;
    for (Device* guest : { &first, &second, &late }) {
        int common = compare(host, *guest, same);
        printf("     %d quadros em comum\n", common);
        check(common > 300 && same, "o convidado ficou igual ao dono em todos os quadros");
    }
    check(compare(first, late, same) > 300 && same, "os convidados ficaram iguais entre si");
    check(host.netplay.info().desyncFrame == 0 && first.netplay.info().desyncFrame == 0 &&
          late.netplay.info().desyncFrame == 0, "a conferência da RAM não acusou diferença");

    // Um convidado de estado diferente tem de ser acusado pela conferência.
    first.corrupt = true;
    check(waitFor([&] { return first.netplay.info().desyncFrame != 0; }, 6000), "a conferência acusa a dessincronia");
    check(waitFor([&] { return host.netplay.info().desyncFrame != 0; }, 3000), "o dono fica sabendo da dessincronia");

    host.finish();
    check(waitFor([&] { return late.netplay.info().error == Netplay::CONNECTION_LOST; }, 5000), "o convidado percebe que o dono saiu");
    for (Device* device : { &first, &late, &wrong, &extra }) device->finish();

    printf(failures == 0 ? "\nTudo certo.\n" : "\n%d falhas.\n", failures);
    return failures == 0 ? 0 : 1;
}
