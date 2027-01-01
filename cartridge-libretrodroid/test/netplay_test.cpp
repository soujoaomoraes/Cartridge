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
        // A entrada de quem chega (o estado dele no cabo link) muda o jogo: se o dono a aplicasse
        // depois de tirar o estado da partida, quem entra ficaria diferente dele.
        core.loadEntry = [this](int slot, int kind, const std::vector<int8_t>& data) {
            if (data == std::vector<int8_t> { 66 }) return false;  // um jogo que o núcleo não aceita
            std::lock_guard<std::mutex> lock(logMutex);
            entries.push_back({ slot, kind, data });
            state ^= Netplay::hash(data.data(), data.size(), static_cast<uint64_t>(slot * 10 + kind));
            return true;
        };
        // Cabo link com jogos diferentes (spec 0017, passo 4): troca a ROM do GBA de quem chega.
        // A ROM de cada GBA não vai no estado (como no núcleo de verdade): quem não trocar fica diferente.
        core.loadRom = [this](int slot, const std::string& romId) {
            if (romId == "falta" || romId == lacks) return false;  // uma ROM que este aparelho não tem
            if (slot >= gbas) return false;                          // GBA que não existe nesta partida
            std::lock_guard<std::mutex> lock(logMutex);
            roms.push_back({ slot, romId });
            slotRoms[slot] = romId;
            return true;
        };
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
                {
                    std::lock_guard<std::mutex> lock(logMutex);
                    for (int slot = 0; slot < gbas; slot++) {
                        state = Netplay::hash(slotRoms[slot].data(), slotRoms[slot].size(), state + slot);
                    }
                }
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
    struct Entry { int slot; int kind; std::vector<int8_t> data; };
    std::vector<Entry> entries;  // dono: as entradas aplicadas
    std::vector<std::pair<int, std::string>> roms;  // as ROMs trocadas (GBA, identidade)
    std::string slotRoms[4];  // a ROM de cada GBA (o jogo aberto, no começo)
    std::string lacks;        // uma ROM que este aparelho não tem
    int gbas = 4;             // quantos GBAs o núcleo deste aparelho tem

    void opened(const std::string& romId) {
        for (auto& rom : slotRoms) rom = romId;
    }

    std::string romAt(int slot) {
        std::lock_guard<std::mutex> lock(logMutex);
        return slotRoms[slot < 0 ? 0 : slot];
    }

    std::vector<std::pair<int, std::string>> swappedRoms() {
        std::lock_guard<std::mutex> lock(logMutex);
        return roms;
    }

    std::vector<Entry> appliedEntries() {
        std::lock_guard<std::mutex> lock(logMutex);
        return entries;
    }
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

// A gravação de um aparelho (Netplay::record): quadro → "botões1 botões2 botões3 botões4 resumo".
std::map<uint32_t, std::string> readRecording(const std::string& dir) {
    std::map<uint32_t, std::string> lines;
    FILE* file = fopen((dir + "/quadros.txt").c_str(), "r");
    if (!file) return lines;
    char line[256];
    while (fgets(line, sizeof(line), file)) {
        char* rest = nullptr;
        unsigned long frame = strtoul(line, &rest, 10);
        if (rest && *rest == ' ') lines[static_cast<uint32_t>(frame)] = rest + 1;
    }
    fclose(file);
    return lines;
}

// O quadro de um arquivo de entrada gravado (entrada-<quadro>.bin: quadro, tamanho, estado, save).
bool readEntry(const std::string& path, int64_t& frame, std::vector<int8_t>& state) {
    FILE* file = fopen(path.c_str(), "rb");
    if (!file) return false;
    uint64_t size = 0;
    bool ok = fread(&frame, 8, 1, file) == 1 && fread(&size, 8, 1, file) == 1 && size < (1u << 20);
    if (ok) {
        state.resize(size);
        ok = fread(state.data(), 1, size, file) == size;
    }
    fclose(file);
    return ok;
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
    // Quem saiu do cabo no GBA 2 continua nele: o controle do celular (porta 0) move o GBA 2.
    check(Netplay::localInputPort(1, 1) == 0 && Netplay::localInputPort(0, 1) == 1 && Netplay::localInputPort(2, 1) == 2,
          "fora da partida, o controle do celular vai para o GBA que ele mostra");
    check(Netplay::localInputPort(0, 0) == 0 && Netplay::localInputPort(3, 0) == 3, "no GBA 1, nada muda");

    Device host(1, 7), first(2, 1), second(3, 2), late(4, 3), wrong(5, 4), extra(6, 5), refused(7, 6), romless(8, 7);

    // Para achar dessincronia de verdade: o dono e o primeiro convidado gravam a partida.
    char base[] = "/tmp/netplay_gravacao_XXXXXX";
    const std::string recordDir = mkdtemp(base) ? base : "/tmp";
    host.netplay.record(recordDir + "/dono");
    first.netplay.record(recordDir + "/convidado");

    host.opened("FR");
    second.opened("LG");
    // O app diz o texto da resposta antes de criar a partida: criar não pode apagá-lo.
    host.netplay.setMatchInfo("GBA1=FR");
    host.netplay.host(port, game, "FR");
    host.start();
    sleepMs(200);
    check(host.netplay.info().phase == Netplay::WAITING, "o dono espera jogando sozinho");

    // Cabo com jogos diferentes (spec 0017, passo 4): antes de entrar, quem chega pergunta que jogos a
    // partida usa (QUERY); o dono responde com o texto do app e guarda a pergunta para o app preparar a ROM.
    std::string reply;
    check(Netplay::query("127.0.0.1", port, "LG", reply) && reply == "GBA1=FR", "a pergunta devolve o texto do dono");
    auto asked = host.netplay.takeQueries();
    check(asked.size() == 1 && asked[0] == "LG", "o dono fica sabendo do jogo de quem perguntou");
    check(host.netplay.takeQueries().empty(), "cada pergunta é entregue uma vez");
    check(host.netplay.info().players == 1, "perguntar não ocupa vaga");
    check(!Netplay::query("127.0.0.1", port + 1, "LG", reply), "sem partida, a pergunta falha");
    for (int i = 0; i < 30; i++) Netplay::query("127.0.0.1", port, "LG", reply);
    check(waitFor([&] { Netplay::query("127.0.0.1", port, "LG", reply); return host.netplay.info().connections <= 2; }, 3000),
          "quem só pergunta não deixa conexão aberta no dono");
    Netplay::query("127.0.0.1", port, std::string("L\nG\x01", 4), reply);
    {
        auto pending = host.netplay.takeQueries();
        bool clean = true;
        for (auto& rom : pending) clean = clean && rom == "LG";
        check(clean && !pending.empty() && pending.size() <= 32, "só identidades com letras visíveis chegam ao app, numa fila curta");
    }

    // Cabo link (spec 0017): cada convidado leva a própria entrada (o estado, tipo 0, ou o save, tipo 1).
    const std::vector<int8_t> firstEntry(300000, 5);  // maior que os 64 KB de antes
    const std::vector<int8_t> secondEntry = { 1, 2, 3 };
    first.netplay.join("127.0.0.1", port, game, 0, firstEntry);
    second.netplay.join("127.0.0.1", port, game, 1, secondEntry, "LG");
    first.start();
    second.start();
    check(waitFor([&] { return host.netplay.info().players == 3; }, 5000), "dois convidados entraram");
    check(waitFor([&] { return first.netplay.info().phase == Netplay::RUNNING; }, 5000), "o convidado está jogando");
    check(first.sram == host.sram, "o convidado recebeu o save do dono");
    {
        auto applied = host.appliedEntries();
        bool firstOk = false, secondOk = false;
        for (auto& entry : applied) {
            if (entry.kind == 0 && entry.data == firstEntry) firstOk = entry.slot == 1 || entry.slot == 2;
            if (entry.kind == 1 && entry.data == secondEntry) secondOk = entry.slot == 1 || entry.slot == 2;
        }
        check(applied.size() == 2 && firstOk && secondOk, "o dono aplicou a entrada de cada convidado, uma vez");
        check(first.appliedEntries().empty(), "o convidado não aplica entrada nenhuma");
        auto roms = host.swappedRoms();
        check(roms.size() == 1 && roms[0].second == "LG" && (roms[0].first == 1 || roms[0].first == 2),
              "o dono troca a ROM do GBA de quem traz outro jogo, e só dele");
        int lgSlot = roms.empty() ? -1 : roms[0].first;
        check(waitFor([&] { return first.romAt(lgSlot) == "LG"; }, 3000) && first.romAt(0) == "FR",
              "quem já estava põe a ROM nova no GBA de quem chegou");
        check(second.romAt(0) == "FR" && second.romAt(lgSlot) == "LG",
              "quem chega com outro jogo põe a ROM do dono nos outros GBAs");
    }
    check(host.netplay.info().delay == Netplay::MIN_DELAY, "na mesma máquina, o dono usa a margem mínima");
    check(first.netplay.info().delay == host.netplay.info().delay, "o convidado usa a margem do dono");
    sleepMs(1500);

    // Quem traz um jogo que o núcleo do dono não aceita é recusado e não ocupa vaga.
    // Aqui ele traz outra ROM: o dono já trocou a ROM do GBA quando recusa o estado, e todos recarregam.
    refused.netplay.join("127.0.0.1", port, game, 0, { 66 }, "LG");
    refused.start();
    check(waitFor([&] { return refused.netplay.info().error == Netplay::ENTRY_REFUSED; }, 5000),
          "quem traz um jogo que não entra é recusado");
    check(host.netplay.info().players == 3, "a recusa não ocupa vaga");
    sleepMs(500);

    romless.netplay.join("127.0.0.1", port, game, 0, { 9 }, "falta");
    romless.start();
    check(waitFor([&] { return romless.netplay.info().error == Netplay::ROM_MISSING; }, 5000),
          "quem traz um jogo que o dono não tem é recusado");
    check(host.netplay.info().players == 3 && host.appliedEntries().size() == 2,
          "sem a ROM, o estado de quem chega nem é aplicado");
    sleepMs(500);

    late.netplay.join("127.0.0.1", port, game);  // sem entrada, como no jogar com amigos
    late.start();
    check(waitFor([&] { return host.netplay.info().players == 4; }, 5000), "o terceiro entrou no meio do jogo");
    check(waitFor([&] { return late.netplay.info().player == 3; }, 5000), "o terceiro é o jogador 4");
    check(host.appliedEntries().size() == 2, "quem entra sem entrada não chama o núcleo, e as antigas não voltam");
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

    // Quem não tem a ROM de algum GBA da partida (aqui, a do dono) não consegue jogar igual: sai.
    Device stranger(9, 8);
    stranger.opened("LG");
    stranger.lacks = "FR";
    stranger.netplay.join("127.0.0.1", port, game, 0, { 4 }, "LG");
    stranger.start();
    check(waitFor([&] { return stranger.netplay.info().error == Netplay::ROM_MISSING; }, 5000),
          "quem não tem o jogo do dono não entra");
    check(waitFor([&] { return host.netplay.info().players == 3; }, 5000), "o dono segue com os outros");
    stranger.finish();
    sleepMs(1500);

    bool same;
    for (Device* guest : { &first, &second, &late }) {
        int common = compare(host, *guest, same);
        printf("     %d quadros em comum\n", common);
        check(common > 300 && same, "o convidado ficou igual ao dono em todos os quadros");
    }
    check(compare(first, late, same) > 300 && same, "os convidados ficaram iguais entre si");
    check(host.netplay.info().desyncFrame == 0 && first.netplay.info().desyncFrame == 0 &&
          late.netplay.info().desyncFrame == 0, "a conferência da RAM não acusou diferença");

    // As gravações: cada quadro jogado junto, com os mesmos botões e o mesmo resumo nos dois aparelhos.
    uint32_t beforeCorrupt = first.netplay.info().frame;
    auto hostLines = readRecording(recordDir + "/dono");
    auto guestLines = readRecording(recordDir + "/convidado");
    int recordedTogether = 0;
    bool recordedSame = true;
    for (auto& [frame, line] : guestLines) {
        if (frame >= beforeCorrupt) break;
        auto found = hostLines.find(frame);
        if (found == hostLines.end()) continue;
        recordedTogether++;
        if (found->second != line) recordedSame = false;
    }
    printf("     %d quadros gravados em comum\n", recordedTogether);
    check(recordedTogether > 300 && recordedSame, "as gravações do dono e do convidado são iguais quadro a quadro");
    auto hostLog = host.snapshot();
    bool hashMatches = !hostLines.empty();
    for (auto& [frame, line] : hostLines) {
        auto found = hostLog.find(frame + 1);  // o log do teste anota o quadro seguinte
        if (found == hostLog.end()) continue;
        char expected[32];
        snprintf(expected, sizeof(expected), "%016llx\n", static_cast<unsigned long long>(found->second));
        if (line.size() < 17 || line.compare(line.size() - 17, 17, expected) != 0) hashMatches = false;
    }
    check(hashMatches, "a gravação traz o resumo da RAM depois de cada quadro");
    int64_t entryFrame = -1;
    std::vector<int8_t> entryState;
    bool entryOk = !guestLines.empty() &&
        readEntry(recordDir + "/convidado/entrada-" + std::to_string(guestLines.begin()->first) + ".bin", entryFrame, entryState);
    check(entryOk && entryFrame == guestLines.begin()->first && entryState.size() == sizeof(uint64_t),
          "o convidado grava o estado com que entrou, no quadro em que começa a jogar");

    // Um convidado de estado diferente tem de ser acusado pela conferência.
    first.corrupt = true;
    check(waitFor([&] { return first.netplay.info().desyncFrame != 0; }, 6000), "a conferência acusa a dessincronia");
    check(waitFor([&] { return host.netplay.info().desyncFrame != 0; }, 3000), "o dono fica sabendo da dessincronia");

    // Partida de 2 GBAs (o teste do M15 × Moto): o dono com Leaf Green, quem chega com Fire Red. Os
    // GBAs 3 e 4 não existem; o convidado não pode tentar trocar a ROM deles.
    {
        int pairPort = port + 3;
        Device leaf(11, 1), fire(12, 2);
        leaf.opened("LG");
        fire.opened("FR");
        leaf.gbas = fire.gbas = 2;
        leaf.netplay.setRomSlots(2);
        fire.netplay.setRomSlots(2);
        leaf.netplay.host(pairPort, game, "LG");
        leaf.start();
        sleepMs(200);
        fire.netplay.join("127.0.0.1", pairPort, game, 0, { 5 }, "FR");
        fire.start();
        check(waitFor([&] { return fire.netplay.info().phase == Netplay::RUNNING; }, 5000) &&
              fire.netplay.info().error == Netplay::NONE, "2 GBAs com jogos diferentes: quem chega entra");
        check(fire.romAt(0) == "LG" && fire.romAt(1) == "FR" && leaf.romAt(1) == "FR",
              "cada GBA com a ROM certa nos dois aparelhos");
        sleepMs(800);
        bool pairSame;
        check(compare(leaf, fire, pairSame) > 100 && pairSame, "os dois ficam iguais");
        fire.finish();
        leaf.finish();
    }

    host.finish();
    check(waitFor([&] { return late.netplay.info().error == Netplay::CONNECTION_LOST; }, 5000), "o convidado percebe que o dono saiu");
    for (Device* device : { &first, &late, &wrong, &extra, &refused, &romless }) device->finish();

    printf(failures == 0 ? "\nTudo certo.\n" : "\n%d falhas.\n", failures);
    return failures == 0 ? 0 : 1;
}
