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

#include "netplay.h"

#include <arpa/inet.h>
#include <netinet/in.h>
#include <netinet/tcp.h>
#include <sys/socket.h>
#include <sys/stat.h>
#include <sys/time.h>
#include <unistd.h>
#include <algorithm>
#include <cmath>
#include <cstring>
#include <cstdio>

#ifdef __ANDROID__
#include <android/log.h>
#define NP_LOG(...) __android_log_print(ANDROID_LOG_INFO, "CartridgeNetplay", __VA_ARGS__)
#else
#include <cstdio>
#define NP_LOG(...) (fprintf(stderr, "[netplay] " __VA_ARGS__), fputc('\n', stderr))
#endif

// Os mesmos valores de libretro.h (para o arquivo compilar sozinho no teste).
#define NP_DEVICE_MASK 0xff
#define NP_DEVICE_JOYPAD 1
#define NP_DEVICE_ANALOG 5

namespace libretrodroid {

namespace {

constexpr uint32_t MAX_MESSAGE = 256u * 1024u * 1024u;  // estado de um jogo, do dono para o convidado
constexpr uint32_t MAX_GUEST_MESSAGE = 64u * 1024u;      // tudo o que um convidado manda é pequeno...
constexpr uint32_t MAX_HELLO = 8u * 1024u * 1024u;       // ...menos o HELLO, com a entrada do cabo link
constexpr int SEND_TIMEOUT_SECONDS = 4;
constexpr size_t PAD_BYTES = 10;
constexpr double FRAME_MS = 1000.0 / 60.0;

uint64_t nowNs() {
    return std::chrono::duration_cast<std::chrono::nanoseconds>(
        std::chrono::steady_clock::now().time_since_epoch()).count();
}

bool readFully(int fd, void* buffer, size_t size) {
    auto* out = static_cast<uint8_t*>(buffer);
    size_t done = 0;
    while (done < size) {
        ssize_t got = recv(fd, out + done, size - done, 0);
        if (got <= 0) return false;
        done += got;
    }
    return true;
}

bool readMessage(int fd, uint8_t& type, std::vector<uint8_t>& payload, uint32_t maxSize = MAX_MESSAGE) {
    uint8_t header[5];
    if (!readFully(fd, header, sizeof(header))) return false;
    uint32_t size;
    memcpy(&size, header + 1, 4);
    if (size > maxSize) return false;
    type = header[0];
    payload.resize(size);
    return size == 0 || readFully(fd, payload.data(), size);
}

void noDelay(int fd) {
    int one = 1;
    setsockopt(fd, IPPROTO_TCP, TCP_NODELAY, &one, sizeof(one));
}

// Um envio que não anda por SEND_TIMEOUT_SECONDS desiste (a linha do núcleo não pode travar).
void sendTimeout(int fd) {
    timeval timeout { SEND_TIMEOUT_SECONDS, 0 };
    setsockopt(fd, SOL_SOCKET, SO_SNDTIMEO, &timeout, sizeof(timeout));
}

void closeFd(int fd) {
    if (fd < 0) return;
    shutdown(fd, SHUT_RDWR);
    ::close(fd);
}

// Escrita e leitura simples, em little-endian (ARM e x86 são).
struct Writer {
    std::vector<uint8_t> data;
    template<typename T> void put(T value) {
        size_t at = data.size();
        data.resize(at + sizeof(T));
        memcpy(data.data() + at, &value, sizeof(T));
    }
    void bytes(const void* source, size_t size) {
        put<uint32_t>(size);
        size_t at = data.size();
        data.resize(at + size);
        if (size > 0) memcpy(data.data() + at, source, size);
    }
    void pad(const NetplayPad& pad) {
        put(pad.buttons);
        for (int16_t axis : pad.analog) put(axis);
    }
};

struct Reader {
    const std::vector<uint8_t>& data;
    size_t at = 0;
    bool ok = true;
    template<typename T> T get() {
        T value {};
        if (at + sizeof(T) > data.size()) { ok = false; return value; }
        memcpy(&value, data.data() + at, sizeof(T));
        at += sizeof(T);
        return value;
    }
    std::vector<int8_t> bytes() {
        uint32_t size = get<uint32_t>();
        if (!ok || at + size > data.size()) { ok = false; return {}; }
        std::vector<int8_t> out(data.begin() + at, data.begin() + at + size);
        at += size;
        return out;
    }
    NetplayPad pad() {
        NetplayPad pad;
        pad.buttons = get<uint16_t>();
        for (int16_t& axis : pad.analog) axis = get<int16_t>();
        return pad;
    }
};

}

uint64_t Netplay::hash(const void* data, size_t size, uint64_t seed) {
    // FNV-1a de 8 em 8 bytes (a RAM do N64 tem 8 MB e isto roda a cada 2 segundos).
    uint64_t value = seed;
    auto* bytes = static_cast<const uint8_t*>(data);
    size_t i = 0;
    for (; i + 8 <= size; i += 8) {
        uint64_t word;
        memcpy(&word, bytes + i, 8);
        value ^= word;
        value *= 1099511628211ULL;
    }
    for (; i < size; i++) {
        value ^= bytes[i];
        value *= 1099511628211ULL;
    }
    return value;
}

// A margem cobre uma ida e volta e meia (folga para a variação da rede) mais o quadro em andamento.
uint32_t Netplay::delayFor(double rttMs) {
    double frames = std::ceil(std::max(0.0, rttMs) * 1.5 / FRAME_MS) + 1;
    return static_cast<uint32_t>(std::clamp(frames, double(MIN_DELAY), double(MAX_DELAY)));
}

void Netplay::ping(const std::shared_ptr<Peer>& peer) {
    Writer out;
    out.put<uint64_t>(nowNs());
    send(peer->fd, peer->sendMutex, PING, out.data);
}

bool Netplay::send(int fd, std::mutex& lock, uint8_t type, const std::vector<uint8_t>& payload) {
    if (fd < 0) return false;
    std::vector<uint8_t> buffer(5 + payload.size());
    buffer[0] = type;
    auto size = static_cast<uint32_t>(payload.size());
    memcpy(buffer.data() + 1, &size, 4);
    if (!payload.empty()) memcpy(buffer.data() + 5, payload.data(), payload.size());
    std::lock_guard<std::mutex> guard(lock);
    size_t done = 0;
    while (done < buffer.size()) {
        ssize_t sent = ::send(fd, buffer.data() + done, buffer.size() - done, MSG_NOSIGNAL);
        if (sent <= 0) return false;
        done += sent;
    }
    return true;
}

// --- Começo e fim -----------------------------------------------------------------------------

void Netplay::host(int port, const std::string& id, const std::string& rom) {
    stop();
    std::lock_guard<std::mutex> coreLock(coreMutex);
    romId = rom;
    for (auto& slotRom : slotRoms) slotRom = rom;
    {
        std::lock_guard<std::mutex> lock(mutex);
        isHost = true;
        localPlayer = 0;
    }
    openRecording();
    gameId = id;
    phase = WAITING;
    active = true;

    listenFd = socket(AF_INET, SOCK_STREAM, 0);
    int one = 1;
    setsockopt(listenFd, SOL_SOCKET, SO_REUSEADDR, &one, sizeof(one));
    sockaddr_in addr {};
    addr.sin_family = AF_INET;
    addr.sin_addr.s_addr = htonl(INADDR_ANY);
    addr.sin_port = htons(port);
    if (bind(listenFd, reinterpret_cast<sockaddr*>(&addr), sizeof(addr)) != 0 || listen(listenFd, 4) != 0) {
        NP_LOG("host: porta %d ocupada (%s)", port, strerror(errno));
        closeFd(listenFd);
        listenFd = -1;
        fail(PORT_BUSY);
        return;
    }
    NP_LOG("host: esperando na porta %d (%s)", port, gameId.c_str());
    worker = std::thread([this] { acceptLoop(); });
}

void Netplay::join(const std::string& address, int port, const std::string& id, int kind,
                   std::vector<int8_t> data, const std::string& rom) {
    stop();
    std::lock_guard<std::mutex> coreLock(coreMutex);
    {
        std::lock_guard<std::mutex> lock(mutex);
        isHost = false;
        localPlayer = 0;
    }
    openRecording();
    gameId = id;
    entryKind = data.empty() ? -1 : kind;
    entry = std::move(data);
    romId = rom;
    for (auto& slotRom : slotRoms) slotRom = rom;
    phase = CONNECTING;
    active = true;
    NP_LOG("convidado: entrando em %s:%d (%s)", address.c_str(), port, gameId.c_str());
    worker = std::thread([this, address, port] { guestLoop(address, port); });
}

void Netplay::stop() {
    active = false;
    lockstep = false;
    std::vector<std::shared_ptr<Peer>> all;
    {
        std::lock_guard<std::mutex> lock(mutex);
        if (listenFd >= 0) shutdown(listenFd, SHUT_RDWR);
        if (hostFd >= 0) shutdown(hostFd, SHUT_RDWR);
        for (auto& peer : peers) {
            if (peer->fd >= 0) shutdown(peer->fd, SHUT_RDWR);
        }
        all = peers;
    }
    if (worker.joinable()) worker.join();
    for (auto& peer : all) {
        if (peer->reader.joinable()) peer->reader.join();
    }

    std::lock_guard<std::mutex> coreLock(coreMutex);
    if (recordFile) fclose(recordFile);
    recordFile = nullptr;
    std::lock_guard<std::mutex> lock(mutex);
    if (listenFd >= 0) ::close(listenFd);
    listenFd = -1;
    if (hostFd >= 0) ::close(hostFd);
    hostFd = -1;
    for (auto& peer : peers) {
        if (peer->fd >= 0) ::close(peer->fd);
        peer->fd = -1;
    }
    peers.clear();
    for (auto& slot : slots) slot = nullptr;
    welcome = nullptr;
    entry = {};  // Cartridge (spec 0017)
    entryKind = -1;
    romId.clear();  // matchInfo e queries ficam: o app diz o texto antes de criar a partida
    resendState = false;
    frames.clear();
    hostHashes.clear();
    localHashes.clear();
    localInputs.clear();
    error = NONE;
    desyncFrame = 0;
    stalls = 0;
    stalling = false;
    activeMask = 0;
    delay = 0;
    lockstep = false;
    phase = OFF;
}

void Netplay::record(const std::string& dir) {
    std::lock_guard<std::mutex> coreLock(coreMutex);
    recordDir = dir;
}

void Netplay::openRecording() {
    if (recordDir.empty()) return;
    mkdir(recordDir.c_str(), 0700);
    recordFile = fopen((recordDir + "/quadros.txt").c_str(), "w");
    if (!recordFile) {
        NP_LOG("gravação: não abri %s (%s)", recordDir.c_str(), strerror(errno));
        return;
    }
    setvbuf(recordFile, nullptr, _IOLBF, 0);  // linha a linha: o que já foi jogado sobrevive se o app fechar
    NP_LOG("gravação: em %s", recordDir.c_str());
}

void Netplay::recordEntry(uint32_t at, const std::vector<int8_t>& state, const std::vector<int8_t>& sram) {
    if (!recordFile) return;
    std::string path = recordDir + "/entrada-" + std::to_string(at) + ".bin";
    FILE* file = fopen(path.c_str(), "wb");
    if (!file) return;
    int64_t frameAt = at;
    uint64_t size = state.size();
    fwrite(&frameAt, 8, 1, file);
    fwrite(&size, 8, 1, file);
    fwrite(state.data(), 1, state.size(), file);
    fwrite(sram.data(), 1, sram.size(), file);
    fclose(file);
}

void Netplay::fail(int code) {
    {
        std::lock_guard<std::mutex> lock(mutex);
        if (error == NONE) error = code;
    }
    NP_LOG("parou (erro %d)", code);
    phase = FAILED;
}

Netplay::Info Netplay::info() {
    std::lock_guard<std::mutex> lock(mutex);
    Info result;
    result.phase = phase.load();
    result.connections = static_cast<int>(peers.size());
    result.player = localPlayer;
    result.frame = frame;
    result.stalls = stalls;
    result.desyncFrame = desyncFrame;
    result.error = error;
    result.delay = delay.load();
    if (isHost) {
        result.players = 1;
        for (unsigned i = 1; i < MAX_PLAYERS; i++) {
            if (slots[i] && !slots[i]->closed) result.players++;
        }
    } else {
        result.players = __builtin_popcount(activeMask);
    }
    return result;
}

// --- Rede do dono -----------------------------------------------------------------------------

void Netplay::acceptLoop() {
    while (active) {
        int fd = accept(listenFd, nullptr, nullptr);
        if (fd < 0) break;
        if (!active) {
            closeFd(fd);
            break;
        }
        reapClosed();
        noDelay(fd);
        sendTimeout(fd);
        auto peer = std::make_shared<Peer>();
        peer->fd = fd;
        std::lock_guard<std::mutex> lock(mutex);
        if (!active) {
            closeFd(fd);
            break;
        }
        peers.push_back(peer);
        peer->reader = std::thread([this, peer] { peerLoop(peer); });
    }
}

void Netplay::reapClosed() {
    std::vector<std::shared_ptr<Peer>> done;
    {
        std::lock_guard<std::mutex> lock(mutex);
        for (auto it = peers.begin(); it != peers.end();) {
            auto& peer = *it;
            bool seated = peer->slot > 0 && slots[peer->slot] == peer;
            if (peer->closed && !seated) {
                done.push_back(peer);
                it = peers.erase(it);
            } else {
                ++it;
            }
        }
    }
    for (auto& peer : done) {
        if (peer->fd >= 0) shutdown(peer->fd, SHUT_RDWR);
        if (peer->reader.joinable()) peer->reader.join();
        std::lock_guard<std::mutex> sendLock(peer->sendMutex);
        if (peer->fd >= 0) ::close(peer->fd);
        peer->fd = -1;
    }
}

// Identidade de ROM vinda da rede (cabo link, passo 4): só letras visíveis e curta; outra coisa é ignorada.
static bool validRomId(const std::vector<int8_t>& bytes) {
    if (bytes.size() > 96) return false;
    for (auto c : bytes) {
        auto code = static_cast<uint8_t>(c);
        if (code < 0x20 || code > 0x7E) return false;
    }
    return true;
}

void Netplay::peerLoop(std::shared_ptr<Peer> peer) {
    uint8_t type;
    std::vector<uint8_t> payload;
    bool greeted = false;
    while (active && readMessage(peer->fd, type, payload, greeted ? MAX_GUEST_MESSAGE : MAX_HELLO)) {
        greeted = true;
        Reader in { payload };
        switch (type) {
            case QUERY: {
                // Só pergunta (cabo link, passo 4): responde com o texto do app e fecha, sem ocupar vaga.
                uint32_t protocol = in.get<uint32_t>();
                auto romBytes = in.bytes();
                Writer out;
                uint8_t answer = INFO;
                if (!in.ok || protocol != PROTOCOL) {
                    answer = REJECT;
                    out.put<int32_t>(DIFFERENT_VERSION);
                } else {
                    std::lock_guard<std::mutex> lock(mutex);
                    std::string rom(romBytes.begin(), romBytes.end());
                    if (!rom.empty() && validRomId(romBytes) && queries.size() < 32) queries.push_back(rom);
                    out.bytes(matchInfo.data(), matchInfo.size());
                }
                send(peer->fd, peer->sendMutex, answer, out.data);
                shutdown(peer->fd, SHUT_RDWR);
                break;
            }
            case HELLO: {
                uint32_t protocol = in.get<uint32_t>();
                auto idBytes = in.bytes();
                std::string id(idBytes.begin(), idBytes.end());
                int kind = in.get<int32_t>();
                auto data = in.bytes();
                auto romBytes = in.bytes();
                int reason = NONE;
                if (!in.ok || protocol != PROTOCOL) reason = DIFFERENT_VERSION;
                else if (id != gameId) reason = DIFFERENT_GAME;
                if (reason != NONE) {
                    NP_LOG("host: recusou um convidado (motivo %d, jogo %s)", reason, id.c_str());
                    Writer out;
                    out.put<int32_t>(reason);
                    send(peer->fd, peer->sendMutex, REJECT, out.data);
                    shutdown(peer->fd, SHUT_RDWR);
                    break;
                }
                {
                    std::lock_guard<std::mutex> lock(mutex);
                    if (kind >= 0 && !data.empty()) {
                        peer->entryKind = kind;
                        peer->entry = std::move(data);
                        NP_LOG("host: convidado trouxe a entrada (tipo %d, %zu bytes)", kind, peer->entry.size());
                    }
                    if (validRomId(romBytes)) peer->romId.assign(romBytes.begin(), romBytes.end());
                }
                ping(peer);  // vaga só depois de medir a rede (PONG)
                break;
            }
            case PONG: {
                uint64_t sentAt = in.get<uint64_t>();
                if (!in.ok || peer->pongs >= PINGS) break;
                double rtt = (nowNs() - sentAt) / 1e6;
                std::lock_guard<std::mutex> lock(mutex);
                peer->rttMs = std::max(peer->rttMs, rtt);
                if (++peer->pongs < PINGS) {
                    ping(peer);
                } else {
                    NP_LOG("host: rede até o convidado: %.1f ms de ida e volta (pior de %d)", peer->rttMs, PINGS);
                    peer->ready = true;
                }
                break;
            }
            case INPUT: {
                uint32_t inputFrame = in.get<uint32_t>();
                NetplayPad pad = in.pad();
                if (!in.ok) break;
                std::lock_guard<std::mutex> lock(mutex);
                bool plausible = inputFrame >= frame && inputFrame <= frame + 16 * MAX_DELAY;
                if (peer->slot > 0 && plausible) peer->inputs[inputFrame] = pad;
                break;
            }
            case DESYNC: {
                uint32_t at = in.get<uint32_t>();
                std::lock_guard<std::mutex> lock(mutex);
                if (in.ok && desyncFrame == 0) desyncFrame = at;
                NP_LOG("host: o jogador %d dessincronizou no quadro %u", peer->slot + 1, at);
                break;
            }
            default:
                break;
        }
    }
    std::lock_guard<std::mutex> lock(mutex);
    peer->closed = true;
}

void Netplay::close(const std::shared_ptr<Peer>& peer) {
    if (peer->fd >= 0) shutdown(peer->fd, SHUT_RDWR);
    peer->closed = true;
}

// --- Rede do convidado ------------------------------------------------------------------------

void Netplay::guestLoop(std::string address, int port) {
    sockaddr_in addr {};
    addr.sin_family = AF_INET;
    addr.sin_port = htons(port);
    if (inet_pton(AF_INET, address.c_str(), &addr.sin_addr) != 1) {
        fail(NOT_FOUND);
        return;
    }

    int fd = -1;
    for (int attempt = 0; attempt < 10 && active; attempt++) {
        fd = socket(AF_INET, SOCK_STREAM, 0);
        timeval timeout { 3, 0 };
        setsockopt(fd, SOL_SOCKET, SO_SNDTIMEO, &timeout, sizeof(timeout));
        if (connect(fd, reinterpret_cast<sockaddr*>(&addr), sizeof(addr)) == 0) break;
        ::close(fd);
        fd = -1;
        std::this_thread::sleep_for(std::chrono::seconds(1));
    }
    if (fd < 0) {
        if (active) fail(NOT_FOUND);
        return;
    }
    sendTimeout(fd);
    noDelay(fd);
    {
        std::lock_guard<std::mutex> lock(mutex);
        if (!active) {
            ::close(fd);
            return;
        }
        hostFd = fd;
    }

    Writer hello;
    hello.put<uint32_t>(PROTOCOL);
    hello.bytes(gameId.data(), gameId.size());
    hello.put<int32_t>(entryKind);
    hello.bytes(entry.data(), entry.size());
    hello.bytes(romId.data(), romId.size());
    entry = {};  // já foi
    if (!send(fd, hostSendMutex, HELLO, hello.data)) {
        NP_LOG("convidado: não consegui mandar o pedido de entrada");
        fail(CONNECTION_LOST);
        return;
    }

    uint8_t type;
    std::vector<uint8_t> payload;
    while (active && readMessage(fd, type, payload)) {
        Reader in { payload };
        switch (type) {
            case WELCOME: {
                auto next = std::make_unique<Welcome>();
                next->slot = in.get<int32_t>();
                next->frame = in.get<uint32_t>();
                next->delay = in.get<uint32_t>();
                next->state = in.bytes();
                next->sram = in.bytes();
                for (unsigned i = 0; i < MAX_PLAYERS; i++) {
                    auto rom = in.bytes();
                    next->roms.emplace_back(rom.begin(), rom.end());
                }
                if (!in.ok || next->slot < 1 || next->slot >= static_cast<int>(MAX_PLAYERS)) break;
                if (next->delay < MIN_DELAY || next->delay > MAX_DELAY) break;
                NP_LOG("convidado: entrou como jogador %d no quadro %u (estado %zu bytes, save %zu bytes)",
                    next->slot + 1, next->frame, next->state.size(), next->sram.size());
                std::lock_guard<std::mutex> lock(mutex);
                welcome = std::move(next);
                break;
            }
            case PING:
                send(fd, hostSendMutex, PONG, payload);
                break;
            case REJECT: {
                int reason = in.get<int32_t>();
                fail(in.ok ? reason : CONNECTION_LOST);
                return;
            }
            case FRAME: {
                uint32_t at = in.get<uint32_t>();
                uint8_t count = in.get<uint8_t>();
                std::vector<NetplayPad> all;
                for (uint8_t i = 0; i < count && i < MAX_PLAYERS; i++) all.push_back(in.pad());
                uint8_t playing = in.get<uint8_t>();
                if (!in.ok) break;
                std::lock_guard<std::mutex> lock(mutex);
                frames[at] = std::move(all);
                activeMask = playing;
                break;
            }
            case HASH: {
                uint32_t at = in.get<uint32_t>();
                uint64_t value = in.get<uint64_t>();
                if (!in.ok) break;
                bool differs = false;
                {
                    std::lock_guard<std::mutex> lock(mutex);
                    hostHashes[at] = value;
                    auto local = localHashes.find(at);
                    if (local != localHashes.end() && local->second != value && desyncFrame == 0) {
                        desyncFrame = at;
                        differs = true;
                    }
                }
                if (differs) {
                    NP_LOG("convidado: DESSINCRONIZOU no quadro %u", at);
                    Writer out;
                    out.put<uint32_t>(at);
                    send(fd, hostSendMutex, DESYNC, out.data);
                }
                break;
            }
            default:
                break;
        }
    }
    if (active) fail(CONNECTION_LOST);
}

// --- Linha do núcleo --------------------------------------------------------------------------

bool Netplay::beforeFrame(const Core& core) {
    if (!active) return true;
    std::lock_guard<std::mutex> coreLock(coreMutex);
    if (!active) return true;
    return isHost ? hostBeforeFrame(core) : guestBeforeFrame(core);
}

// Cabo link (spec 0017): antes de todos recomeçarem, o jogo de cada um que chega vai para o GBA
// dele (Core::loadEntry, na linha do núcleo). Se o núcleo não aceitar, quem chega é recusado: jogar
// com o GBA de outro (ou em branco) e gravá-lo ao sair apagaria o jogo dele.
void Netplay::applyEntries(const Core& core, std::vector<std::shared_ptr<Peer>>& joining) {
    std::vector<std::shared_ptr<Peer>> admitted;
    for (auto& peer : joining) {
        int kind;
        std::vector<int8_t> data;
        std::string rom;
        {
            std::lock_guard<std::mutex> lock(mutex);
            kind = peer->entryKind;
            data = std::move(peer->entry);
            rom = std::move(peer->romId);
            peer->entry = {};
            peer->entryKind = -1;
            peer->romId.clear();
        }
        int refusal = NONE;
        // Primeiro a ROM do jogo dele (cabo com jogos diferentes), depois o estado ou o save em cima dela.
        // Sem identidade, é o jogo do dono (o GBA pode ter ficado com a ROM de quem saiu).
        if (rom.empty()) rom = romId;
        if (core.loadRom && !rom.empty() && rom != slotRoms[peer->slot]) {
            bool swapped = core.loadRom(peer->slot, rom);
            NP_LOG("host: ROM do jogador %d (%s): %s", peer->slot + 1, rom.c_str(), swapped ? "posta" : "não tenho");
            if (swapped) slotRoms[peer->slot] = rom;
            else refusal = ROM_MISSING;
            // O GBA já mudou no dono: se o estado de quem chega for recusado, os outros recarregam.
            if (swapped) resendState = true;
        }
        if (refusal == NONE && core.loadEntry && kind >= 0 && !data.empty()) {
            bool loaded = core.loadEntry(peer->slot, kind, data);
            NP_LOG("host: entrada do jogador %d (tipo %d, %zu bytes): %s", peer->slot + 1, kind, data.size(),
                   loaded ? "aplicada" : "recusada");
            if (!loaded) refusal = ENTRY_REFUSED;
        }
        if (refusal == NONE) {
            admitted.push_back(peer);
            continue;
        }
        NP_LOG("host: jogador %d recusado (erro %d)", peer->slot + 1, refusal);
        std::lock_guard<std::mutex> lock(mutex);
        if (peer->slot > 0 && slots[peer->slot] == peer) slots[peer->slot] = nullptr;
        peer->ready = false;
        Writer out;
        out.put<int32_t>(refusal);
        send(peer->fd, peer->sendMutex, REJECT, out.data);
        close(peer);
    }
    joining = std::move(admitted);
}

unsigned Netplay::localInputPort(unsigned port, unsigned localPort) {
    if (port == localPort) return 0;
    if (port == 0) return localPort;
    return port;
}

void Netplay::setRomSlots(int count) {
    romSlots = std::max(1, std::min(count, static_cast<int>(MAX_PLAYERS)));
}

void Netplay::setMatchInfo(const std::string& text) {
    std::lock_guard<std::mutex> lock(mutex);
    matchInfo = text;
}

std::vector<std::string> Netplay::takeQueries() {
    std::lock_guard<std::mutex> lock(mutex);
    std::vector<std::string> out;
    out.swap(queries);
    return out;
}

bool Netplay::query(const std::string& address, int port, const std::string& rom, std::string& reply, int timeoutMs) {
    sockaddr_in addr {};
    addr.sin_family = AF_INET;
    addr.sin_port = htons(port);
    if (inet_pton(AF_INET, address.c_str(), &addr.sin_addr) != 1) return false;
    int fd = socket(AF_INET, SOCK_STREAM, 0);
    if (fd < 0) return false;
    timeval timeout { timeoutMs / 1000, (timeoutMs % 1000) * 1000 };
    setsockopt(fd, SOL_SOCKET, SO_SNDTIMEO, &timeout, sizeof(timeout));
    setsockopt(fd, SOL_SOCKET, SO_RCVTIMEO, &timeout, sizeof(timeout));
    bool ok = false;
    if (connect(fd, reinterpret_cast<sockaddr*>(&addr), sizeof(addr)) == 0) {
        Writer out;
        out.put<uint32_t>(PROTOCOL);
        out.bytes(rom.data(), rom.size());
        std::mutex lock;
        uint8_t type = 0;
        std::vector<uint8_t> payload;
        if (send(fd, lock, QUERY, out.data) && readMessage(fd, type, payload, MAX_GUEST_MESSAGE) && type == INFO) {
            Reader in { payload };
            auto text = in.bytes();
            if (in.ok) {
                reply.assign(text.begin(), text.end());
                ok = true;
            }
        }
    }
    closeFd(fd);
    return ok;
}

void Netplay::admit(const Core& core, const std::vector<std::shared_ptr<Peer>>& joining,
                    const std::vector<std::shared_ptr<Peer>>& everyone, uint32_t newDelay) {
    if (!lockstep) {
        localInputs.clear();
        lockstep = true;
        phase = RUNNING;
    }
    // A margem pode mudar a cada entrada: os botões do dono já lidos continuam valendo, o que
    // faltar até a nova margem fica sem botões e o resto é lido de novo.
    for (uint32_t f = frame; f < frame + newDelay; f++) localInputs.emplace(f, NetplayPad());
    localInputs.erase(localInputs.lower_bound(frame + newDelay), localInputs.end());
    nextSample = frame + newDelay;
    if (delay != newDelay) NP_LOG("host: margem de %u quadros", newDelay);
    delay = newDelay;
    // Todos partem do mesmo estado carregado, o dono inclusive: o estado salvo de alguns núcleos
    // não guarda tudo, e quem continuasse do estado "vivo" poderia andar diferente.
    auto state = core.serialize();
    auto sram = core.readSram();
    core.unserialize(state);
    recordEntry(frame, state, sram);
    for (auto& peer : joining) {
        NP_LOG("host: jogador %d entrou no quadro %u", peer->slot + 1, frame);
    }
    for (auto& peer : everyone) {
        Writer out;
        out.put<int32_t>(peer->slot);
        out.put<uint32_t>(frame);
        out.put<uint32_t>(newDelay);
        out.bytes(state.data(), state.size());
        out.bytes(sram.data(), sram.size());
        for (auto& slotRom : slotRoms) out.bytes(slotRom.data(), slotRom.size());
        if (!send(peer->fd, peer->sendMutex, WELCOME, out.data)) close(peer);
    }
}

bool Netplay::hostBeforeFrame(const Core& core) {
    if (phase.load() == FAILED) return true;

    std::vector<std::shared_ptr<Peer>> joining;
    std::vector<std::shared_ptr<Peer>> everyone;
    bool anyone = false;
    uint32_t newDelay = delay;
    {
        std::lock_guard<std::mutex> lock(mutex);
        for (unsigned i = 1; i < MAX_PLAYERS; i++) {
            if (slots[i] && slots[i]->closed) {
                NP_LOG("host: jogador %u saiu no quadro %u", i + 1, frame);
                slots[i] = nullptr;
            }
        }
        for (auto& peer : peers) {
            if (!peer->ready || peer->slot > 0 || peer->closed) continue;
            unsigned free = 1;
            while (free < MAX_PLAYERS && slots[free]) free++;
            if (free == MAX_PLAYERS) {
                Writer out;
                out.put<int32_t>(FULL);
                send(peer->fd, peer->sendMutex, REJECT, out.data);
                peer->entry = {};
                close(peer);
                continue;
            }
            peer->slot = static_cast<int>(free);
            slots[free] = peer;
            joining.push_back(peer);
        }
    }

    // Cabo link (spec 0017): o jogo de quem chega entra no GBA dele; quem não entra é recusado.
    if (!joining.empty()) applyEntries(core, joining);
    // Alguém entrou, ou a ROM de um GBA foi trocada e quem a trouxe foi recusado: todos recarregam.
    bool reload = !joining.empty() || resendState;
    resendState = false;

    {
        std::lock_guard<std::mutex> lock(mutex);
        for (unsigned i = 1; i < MAX_PLAYERS; i++) {
            if (slots[i]) everyone.push_back(slots[i]);
        }
        anyone = !everyone.empty();
        // Quem entra faz todos recarregarem neste quadro, com a margem da pior rede entre eles: os
        // botões de cada um voltam a valer a margem depois (até lá, parado), como no começo.
        if (reload) {
            double worst = 0;
            for (auto& peer : everyone) worst = std::max(worst, peer->rttMs);
            newDelay = delayFor(worst);
            for (auto& peer : everyone) peer->firstInput = frame + newDelay;
        }
    }

    if (reload && anyone) admit(core, joining, everyone, newDelay);

    if (!anyone) {
        if (lockstep) NP_LOG("host: todos saíram, voltando a jogar sozinho");
        lockstep = false;
        phase = WAITING;
        return true;
    }

    if (nextSample == frame + delay) {
        localInputs[nextSample] = core.sampleLocal();
        nextSample++;
    }

    std::vector<std::shared_ptr<Peer>> targets;
    uint8_t mask = 1;
    {
        std::lock_guard<std::mutex> lock(mutex);
        NetplayPad next[MAX_PLAYERS];
        next[0] = localInputs[frame];
        bool missing = false;
        for (unsigned i = 1; i < MAX_PLAYERS; i++) {
            auto& peer = slots[i];
            if (!peer || frame < peer->firstInput) continue;
            auto found = peer->inputs.find(frame);
            if (found == peer->inputs.end()) {
                missing = true;
                continue;
            }
            next[i] = found->second;
        }

        if (missing) {
            stalls++;
            auto now = std::chrono::steady_clock::now();
            if (!stalling) {
                stalling = true;
                stallStart = now;
            } else if (now - stallStart > std::chrono::seconds(DROP_AFTER_SECONDS)) {
                for (unsigned i = 1; i < MAX_PLAYERS; i++) {
                    auto& peer = slots[i];
                    if (peer && frame >= peer->firstInput && !peer->inputs.count(frame)) {
                        NP_LOG("host: jogador %u parou de responder", i + 1);
                        close(peer);
                    }
                }
                stalling = false;
            }
            return false;
        }
        stalling = false;

        for (unsigned i = 0; i < MAX_PLAYERS; i++) pads[i] = next[i];
        for (unsigned i = 1; i < MAX_PLAYERS; i++) {
            if (!slots[i]) continue;
            mask |= 1u << i;
            auto& inputs = slots[i]->inputs;
            inputs.erase(inputs.begin(), inputs.upper_bound(frame));
            targets.push_back(slots[i]);
        }
        localInputs.erase(localInputs.begin(), localInputs.upper_bound(frame));
    }

    Writer out;
    out.put<uint32_t>(frame);
    out.put<uint8_t>(MAX_PLAYERS);
    for (auto& pad : pads) out.pad(pad);
    out.put<uint8_t>(mask);
    for (auto& peer : targets) {
        if (!send(peer->fd, peer->sendMutex, FRAME, out.data)) close(peer);
    }
    return true;
}

bool Netplay::guestBeforeFrame(const Core& core) {
    int current = phase.load();
    if (current == FAILED) {
        lockstep = false;
        return true;
    }
    if (current == RUNNING && !lockstep) return true;

    // O estado do dono chega ao entrar e de novo sempre que alguém entra (todos recarregam no mesmo
    // quadro). Já jogando, ele vale no quadro em que foi tirado; o FRAME desse quadro vem depois dele.
    std::unique_ptr<Welcome> ready;
    {
        std::lock_guard<std::mutex> lock(mutex);
        if (welcome && (current == CONNECTING || welcome->frame == frame)) ready = std::move(welcome);
    }
    if (ready) {
        // Cabo com jogos diferentes: cada GBA com a mesma ROM que no dono, antes do estado dele.
        // Só os GBAs que existem: numa partida de 2, o dono manda a ROM dos 4, e os outros dois não há.
        int slots = std::min(static_cast<int>(ready->roms.size()), romSlots.load());
        for (unsigned slot = 0; slot < static_cast<unsigned>(slots); slot++) {
            const auto& rom = ready->roms[slot];
            if (rom.empty() || rom == slotRoms[slot] || !core.loadRom) continue;
            if (!core.loadRom(static_cast<int>(slot), rom)) {
                NP_LOG("convidado: não tenho a ROM do GBA %u (%s)", slot + 1, rom.c_str());
                fail(ROM_MISSING);
                // Sai da partida na hora: o dono não pode ficar esperando os botões de quem não joga.
                std::lock_guard<std::mutex> lock(mutex);
                if (hostFd >= 0) shutdown(hostFd, SHUT_RDWR);
                return true;
            }
            slotRoms[slot] = rom;
        }
        core.writeSram(ready->sram);
        if (!core.unserialize(ready->state)) {
            fail(STATE_FAILED);
            return true;
        }
        recordEntry(ready->frame, ready->state, ready->sram);
        {
            std::lock_guard<std::mutex> lock(mutex);
            frame = ready->frame;
            localPlayer = ready->slot;
            frames.erase(frames.begin(), frames.lower_bound(frame));
        }
        delay = ready->delay;
        nextSample = frame + ready->delay;
        if (current == CONNECTING) {
            lockstep = true;
            phase = RUNNING;
            current = RUNNING;
        }
    } else if (current == CONNECTING) {
        return guestWaited();
    }

    if (nextSample == frame + delay) {
        Writer out;
        out.put<uint32_t>(nextSample);
        out.pad(core.sampleLocal());
        int fd;
        {
            std::lock_guard<std::mutex> lock(mutex);
            fd = hostFd;
        }
        send(fd, hostSendMutex, INPUT, out.data);
        nextSample++;
    }

    {
        std::lock_guard<std::mutex> lock(mutex);
        auto found = frames.find(frame);
        if (found != frames.end()) {
            stalling = false;
            for (unsigned i = 0; i < MAX_PLAYERS; i++) {
                pads[i] = i < found->second.size() ? found->second[i] : NetplayPad();
            }
            frames.erase(frames.begin(), std::next(found));
            return true;
        }
        stalls++;
    }
    return guestWaited();
}

// O convidado esperando o dono: depois de DROP_AFTER_SECONDS sem nada, desiste e joga sozinho.
bool Netplay::guestWaited() {
    auto now = std::chrono::steady_clock::now();
    if (!stalling) {
        stalling = true;
        stallStart = now;
    } else if (now - stallStart > std::chrono::seconds(DROP_AFTER_SECONDS)) {
        NP_LOG("convidado: o dono parou de responder");
        stalling = false;
        fail(CONNECTION_LOST);
        lockstep = false;
        int fd;
        {
            std::lock_guard<std::mutex> lock(mutex);
            fd = hostFd;
        }
        if (fd >= 0) shutdown(fd, SHUT_RDWR);
        return true;
    }
    return false;
}

void Netplay::afterFrame(const Core& core) {
    if (!active) return;
    std::lock_guard<std::mutex> coreLock(coreMutex);
    uint32_t done;
    {
        std::lock_guard<std::mutex> lock(mutex);
        done = ++frame;
    }
    if (!lockstep) return;
    bool check = done % HASH_INTERVAL == 0;
    if (!check && !recordFile) return;

    uint64_t value = core.ramHash();
    if (recordFile) {
        fprintf(recordFile, "%u %04x %04x %04x %04x %016llx\n", done - 1, pads[0].buttons, pads[1].buttons,
                pads[2].buttons, pads[3].buttons, static_cast<unsigned long long>(value));
    }
    if (!check) return;
    if (isHost) {
        Writer out;
        out.put<uint32_t>(done);
        out.put<uint64_t>(value);
        std::vector<std::shared_ptr<Peer>> targets;
        {
            std::lock_guard<std::mutex> lock(mutex);
            for (unsigned i = 1; i < MAX_PLAYERS; i++) {
                if (slots[i]) targets.push_back(slots[i]);
            }
        }
        for (auto& peer : targets) send(peer->fd, peer->sendMutex, HASH, out.data);
        return;
    }

    bool differs = false;
    int fd;
    {
        std::lock_guard<std::mutex> lock(mutex);
        localHashes[done] = value;
        localHashes.erase(localHashes.begin(), localHashes.lower_bound(done > 10 * HASH_INTERVAL ? done - 10 * HASH_INTERVAL : 0));
        hostHashes.erase(hostHashes.begin(), hostHashes.lower_bound(done > 10 * HASH_INTERVAL ? done - 10 * HASH_INTERVAL : 0));
        auto remote = hostHashes.find(done);
        if (remote != hostHashes.end() && remote->second != value && desyncFrame == 0) {
            desyncFrame = done;
            differs = true;
        }
        fd = hostFd;
    }
    if (differs) {
        NP_LOG("convidado: DESSINCRONIZOU no quadro %u", done);
        Writer out;
        out.put<uint32_t>(done);
        send(fd, hostSendMutex, DESYNC, out.data);
    }
}

int16_t Netplay::inputState(unsigned port, unsigned device, unsigned index, unsigned id) const {
    if (port >= MAX_PLAYERS) return 0;
    const NetplayPad& pad = pads[port];
    switch (device & NP_DEVICE_MASK) {
        case NP_DEVICE_JOYPAD:
            return id < 16 ? static_cast<int16_t>((pad.buttons >> id) & 1) : 0;
        case NP_DEVICE_ANALOG:
            return index < 2 && id < 2 ? pad.analog[index * 2 + id] : 0;
        default:
            return 0;
    }
}

}
