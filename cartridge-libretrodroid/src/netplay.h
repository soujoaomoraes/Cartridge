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

#ifndef LIBRETRODROID_NETPLAY_H
#define LIBRETRODROID_NETPLAY_H

#include <atomic>
#include <chrono>
#include <cstdio>
#include <cstdint>
#include <functional>
#include <map>
#include <memory>
#include <mutex>
#include <string>
#include <thread>
#include <vector>

namespace libretrodroid {

/** Os botões e o analógico de um jogador num quadro. */
struct NetplayPad {
    uint16_t buttons = 0;
    int16_t analog[4] = { 0, 0, 0, 0 };  // esquerdo x, y; direito x, y
};

/**
 * Cartridge: jogo com amigos na mesma rede (até 4 jogadores), por "lockstep".
 *
 * Todos rodam o mesmo jogo a partir do mesmo estado e, a cada quadro, com os mesmos botões. Quem
 * cria a partida (o dono, jogador 1) é o centro: cada convidado lê os botões do seu jogador e manda
 * para o dono com alguns quadros de antecedência (a margem, medida pela rede quando alguém entra); o dono junta os botões de todos e devolve a cada
 * convidado o quadro pronto (FRAME). Só o dono decide quem está em cada quadro, então alguém pode
 * entrar ou sair no meio do jogo sem dessincronizar os outros. Quem entra recebe o estado do jogo
 * e o save do dono (WELCOME). Sem convidados, o dono joga normalmente, sem atraso.
 *
 * A cada HASH_INTERVAL quadros o dono manda um resumo da RAM do jogo; cada convidado compara com o
 * seu e avisa se der diferente (dessincronia).
 *
 * Tudo em "beforeFrame", "afterFrame" e "inputState" roda na linha do núcleo; a rede tem linhas
 * próprias.
 */
class Netplay {
public:
    static constexpr uint32_t MIN_DELAY = 2;
    static constexpr uint32_t MAX_DELAY = 8;
    static constexpr uint32_t HASH_INTERVAL = 120;
    static constexpr unsigned MAX_PLAYERS = 4;
    // 4: HELLO com a entrada do convidado; 5: QUERY/INFO e a ROM de quem entra (cabo link, spec 0017)
    static constexpr uint32_t PROTOCOL = 5;
    static constexpr int PINGS = 5;  // idas e voltas medidas quando um convidado chega
    static constexpr int DROP_AFTER_SECONDS = 60;

    enum Phase : int { OFF = 0, CONNECTING = 1, WAITING = 2, RUNNING = 3, FAILED = 4 };
    enum Error : int {
        NONE = 0,
        PORT_BUSY = 1,
        NOT_FOUND = 2,
        CONNECTION_LOST = 3,
        DIFFERENT_GAME = 4,
        FULL = 5,
        DIFFERENT_VERSION = 6,
        STATE_FAILED = 7,
        ENTRY_REFUSED = 8,  // cabo link: o jogo de quem chega não entrou no GBA dele (spec 0017)
        ROM_MISSING = 9,    // cabo link: o dono não tem a ROM do jogo de quem chega (spec 0017, passo 4)
    };

    /** O que a partida precisa do emulador. Tudo é chamado na linha do núcleo. */
    struct Core {
        std::function<std::vector<int8_t>()> serialize;
        std::function<bool(const std::vector<int8_t>&)> unserialize;
        std::function<std::vector<int8_t>()> readSram;
        std::function<void(const std::vector<int8_t>&)> writeSram;
        std::function<uint64_t()> ramHash;
        std::function<NetplayPad()> sampleLocal;
        // Cabo link (spec 0017): aplica no jogo do dono a entrada de quem chega ao jogador slot
        // (1 a 3), antes de tirar o estado da partida. Vazio: a partida ignora as entradas.
        std::function<bool(int slot, int kind, const std::vector<int8_t>& data)> loadEntry;
        // Cabo link com jogos diferentes (passo 4): põe no GBA slot a ROM romId (a identidade que o app
        // deu), antes da entrada. false: o dono não tem essa ROM. Vazio: a identidade é ignorada.
        std::function<bool(int slot, const std::string& romId)> loadRom;
    };

    struct Info {
        int phase = OFF;
        int player = 0;       // 0 = dono (jogador 1); 1 a 3 = convidados
        int players = 0;      // quantos estão jogando, contando este aparelho
        uint32_t frame = 0;
        uint32_t stalls = 0;  // quadros que esperaram a rede
        uint32_t desyncFrame = 0;
        int error = NONE;
        uint32_t delay = 0;   // margem em quadros entre apertar e valer
        int connections = 0;  // dono: conexões abertas (jogadores e perguntas ainda não fechadas)
    };

    ~Netplay() { stop(); }

    // romId: a ROM do jogo aberto (cabo link com jogos diferentes, spec 0017 passo 4); vazio: não usa.
    void host(int port, const std::string& gameId, const std::string& romId = "");
    /**
     * entryKind e entry: a entrada do convidado, levada no HELLO e aplicada pelo dono quando ele
     * entra (Core::loadEntry). No cabo link é o estado (0) ou o save (1) do GBA dele; -1, nenhuma.
     */
    void join(const std::string& address, int port, const std::string& gameId,
              int entryKind = -1, std::vector<int8_t> entry = {}, const std::string& romId = "");

    /**
     * Cabo link com jogos diferentes (spec 0017, passo 4). Dono: o texto que responde às perguntas
     * (o app diz nele a ROM de cada GBA), e as identidades de ROM perguntadas desde a última vez.
     */
    void setMatchInfo(const std::string& text);
    /** Quantos GBAs a partida tem (cabo link): o convidado só troca a ROM desses. Padrão: todos. */
    void setRomSlots(int count);
    std::vector<std::string> takeQueries();

    /**
     * Antes de entrar (sem ocupar vaga): pergunta ao dono que jogos a partida usa, levando a identidade
     * da ROM de quem pergunta. Bloqueia até timeoutMs; true com a resposta do dono em reply.
     */
    static bool query(const std::string& address, int port, const std::string& romId, std::string& reply,
                      int timeoutMs = 3000);
    void stop();

    /**
     * Para achar dessincronia (depuração; chamar antes de host ou join, vazio desliga): grava em dir
     * cada quadro jogado junto em quadros.txt ("quadro botões1 botões2 botões3 botões4 resumo", em
     * hexadecimal; o resumo é o da RAM depois do quadro) e o estado com que todos recomeçam a cada
     * entrada em entrada-<quadro>.bin (quadro e tamanho em 8 bytes cada, o estado e o save), no
     * formato da ferramenta scripts/cabo-teste.
     */
    void record(const std::string& dir);

    bool isActive() const { return active.load(); }
    bool overridesInput() const { return lockstep.load(); }

    /** Antes de cada quadro. Se devolver false, o quadro não roda agora (esperando a rede). */
    bool beforeFrame(const Core& core);
    void afterFrame(const Core& core);
    int16_t inputState(unsigned port, unsigned device, unsigned index, unsigned id) const;

    Info info();

    /** A margem (quadros) para uma ida e volta de rttMs milissegundos. */
    static uint32_t delayFor(double rttMs);
    /**
     * Fora da partida, quem ficou no GBA [localPort] (contado de 0) continua nele: a porta [port] do
     * núcleo lê a porta devolvida (o controle do celular, porta 0, troca de lugar com a dele).
     */
    static unsigned localInputPort(unsigned port, unsigned localPort);

    static uint64_t hash(const void* data, size_t size, uint64_t seed = 1469598103934665603ULL);

private:
    enum MessageType : uint8_t {
        HELLO = 1,    // convidado → dono: versão, jogo, entrada (tipo e bytes)
        WELCOME = 2,  // dono → convidado: jogador, quadro, estado, save
        REJECT = 3,   // dono → convidado: motivo
        INPUT = 4,    // convidado → dono: quadro, botões
        FRAME = 5,    // dono → convidado: quadro, botões de todos
        HASH = 6,     // dono → convidado: quadro, resumo da RAM
        DESYNC = 7,   // convidado → dono: quadro em que deu diferente
        PING = 8,     // dono → convidado: hora do envio (medir a rede)
        PONG = 9,     // convidado → dono: a mesma hora, de volta
        QUERY = 10,   // quem vai entrar → dono: versão, identidade da ROM (só pergunta, não entra)
        INFO = 11,    // dono → quem perguntou: o texto do app sobre a partida
    };

    struct Peer {
        int fd = -1;
        int slot = -1;           // 1 a 3 quando está jogando
        bool ready = false;      // mandou um HELLO válido e espera vaga
        std::atomic<bool> closed { false };
        uint32_t firstInput = 0; // primeiro quadro com os botões dele
        int pongs = 0;           // idas e voltas já medidas
        double rttMs = 0;        // a pior delas
        int entryKind = -1;      // a entrada que veio no HELLO (aplicada uma vez, ao entrar)
        std::vector<int8_t> entry;
        std::string romId;       // a ROM do jogo dele (cabo link, passo 4); vazio: a do dono
        std::map<uint32_t, NetplayPad> inputs;
        std::mutex sendMutex;
        std::thread reader;
    };

    struct Welcome {
        int slot = 0;
        uint32_t frame = 0;
        uint32_t delay = 0;
        std::vector<int8_t> state;
        std::vector<int8_t> sram;
        std::vector<std::string> roms;  // a ROM de cada GBA no dono (vazio: não usa)
    };

    void acceptLoop();
    void reapClosed();  // dono: fecha as conexões que acabaram e não ocupam vaga (perguntas, recusados)
    void peerLoop(std::shared_ptr<Peer> peer);
    void guestLoop(std::string address, int port);
    bool hostBeforeFrame(const Core& core);
    bool guestBeforeFrame(const Core& core);
    bool guestWaited();
    void applyEntries(const Core& core, std::vector<std::shared_ptr<Peer>>& joining);
    void admit(const Core& core, const std::vector<std::shared_ptr<Peer>>& joining,
               const std::vector<std::shared_ptr<Peer>>& everyone, uint32_t newDelay);
    static void ping(const std::shared_ptr<Peer>& peer);
    void fail(int error);
    void close(const std::shared_ptr<Peer>& peer);
    static bool send(int fd, std::mutex& lock, uint8_t type, const std::vector<uint8_t>& payload);

    std::atomic<bool> active { false };
    std::atomic<bool> lockstep { false };
    std::atomic<int> phase { OFF };
    bool isHost = true;
    std::string gameId;
    int entryKind = -1;               // convidado: a entrada que vai no HELLO
    std::vector<int8_t> entry;
    std::string romId;                // a ROM do jogo aberto (o convidado a leva no HELLO)
    std::string slotRoms[MAX_PLAYERS];  // a ROM de cada GBA (só na linha do jogo)
    std::atomic<int> romSlots { static_cast<int>(MAX_PLAYERS) };  // GBAs que existem (setRomSlots)
    std::string matchInfo;            // dono: a resposta às perguntas (protegido por mutex)
    std::vector<std::string> queries; // dono: ROMs perguntadas, para o app (protegido por mutex)
    bool resendState = false;         // dono: trocou a ROM de um GBA sem ninguém entrar; todos recarregam
    int listenFd = -1;
    std::thread worker;

    std::mutex coreMutex;  // a linha do núcleo e o começo/fim da partida
    std::mutex mutex;  // protege tudo abaixo que a rede também mexe
    std::vector<std::shared_ptr<Peer>> peers;  // dono: todos que já conectaram
    std::shared_ptr<Peer> slots[MAX_PLAYERS];  // dono: quem joga em cada porta
    int hostFd = -1;                           // convidado: conexão com o dono
    std::mutex hostSendMutex;
    std::unique_ptr<Welcome> welcome;          // convidado: chegou e falta aplicar
    std::map<uint32_t, std::vector<NetplayPad>> frames;  // convidado: quadros prontos do dono
    std::map<uint32_t, uint64_t> hostHashes;   // convidado
    std::map<uint32_t, uint64_t> localHashes;  // convidado
    int error = NONE;
    int localPlayer = 0;
    uint8_t activeMask = 0;                    // convidado: quem está jogando (bit = porta)
    uint32_t desyncFrame = 0;
    uint32_t frame = 0;
    uint32_t stalls = 0;
    std::atomic<uint32_t> delay { 0 };         // a margem da partida (0 = ainda sem partida)

    // Gravação (record): só na linha do núcleo, depois de host ou join.
    void openRecording();
    void recordEntry(uint32_t at, const std::vector<int8_t>& state, const std::vector<int8_t>& sram);
    std::string recordDir;
    FILE* recordFile = nullptr;

    // Só na linha do núcleo.
    std::map<uint32_t, NetplayPad> localInputs;
    uint32_t nextSample = 0;
    NetplayPad pads[MAX_PLAYERS];
    bool stalling = false;
    std::chrono::steady_clock::time_point stallStart;
};

}

#endif
