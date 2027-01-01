/*
 * Cartridge (GPLv3, spec 0016): ferramenta de teste da sincronia do cabo link, roda no celular.
 *
 * Carrega o núcleo mGBA Splitscreen pela interface libretro (como o app), aperta botões a partir
 * de um roteiro e grava, a cada quadro, um resumo da RAM de todos os GBAs (o mesmo do netplay do app). Serve para
 * repetir num celular só o que o jogar com amigos faz em dois:
 *   dono:      roda do quadro 0, salva o estado no quadro K (--salvar-em K --estado arq).
 *   convidado: roda P quadros por conta própria (--antes P), carrega o estado (--carregar arq) e
 *              segue do quadro K com o mesmo roteiro.
 * Se o convidado for determinístico, os resumos dos dois batem em todos os quadros depois de K.
 *
 * Uso: cabo_teste <nucleo.so> <rom.gba> <roteiro> <saida> [opções]
 *   --quadros N        roda até o quadro N (padrão 600)
 *   --jogadores N      GBAs ligados (padrão 2)
 *   --salvar-em K      salva o estado depois do quadro K em --estado
 *   --carregar ARQ     convidado: carrega ARQ (depois de --antes P quadros sem botões)
 *   --antes P          quadros que o convidado roda antes de carregar (padrão 0)
 *   --estado ARQ       arquivo do estado salvo
 *   --fotos A,B,...    grava <saida>-<quadro>.ppm desses quadros (tela com todos os GBAs)
 *   --fotos-cada N     grava uma foto a cada N quadros
 *   --estado-cada N    a cada N quadros grava também o resumo do estado inteiro (serialize)
 *   --foco N           GBA mostrado e ouvido (splitscreen_focus_player/audio), como o convidado do app
 *   --layout L         splitscreen_layout (padrão auto: foto com todos os GBAs; o app usa focus)
 *   --log 1            mostra o log do núcleo (padrão: escondido)
 *   --srm ARQ          save do jogo (.srm) posto na memória de save ao abrir, como o app faz
 *   --carregar-vezes N quantas vezes o estado é carregado em seguida (padrão 1; teste da correção)
 *   --ram-em N         grava <saida>-ram-<N>.bin com a memória da conferência depois do quadro N
 *   --opcao-em "K chave=valor"  a partir do quadro K o núcleo lê chave=valor (até 8; spec 0017:
 *                      splitscreen_cartridge_estado/save/gravar com "N:arquivo")
 *   --direto-em "K N TIPO ARQ"  depois do quadro K, chama direto o núcleo (spec 0017, passo 2), como
 *                      o motor do app: TIPO estado|save carrega ARQ no GBA N (cartridge_splitscreen_load);
 *                      gravar escreve ARQ e ARQ.srm com o GBA N (cartridge_splitscreen_dump). Até 8; antes
 *                      do --salvar-em do mesmo quadro (o dono carrega quem entra e tira o estado).
 *                      TIPO rom troca a ROM do GBA N por ARQ (cartridge_splitscreen_rom; spec 0017, passo 3)
 *   --rom-gba "N ARQ"  convidado: depois dos --antes quadros (pelo menos 1) e antes de carregar o estado do
 *                      dono, troca a ROM do GBA N por ARQ, como o dono fez (até 4)
 *   --carregar-cru ARQ estado cru (retro_unserialize) carregado ao abrir; serve para o mGBA normal
 *                      carregar um estado gravado pelo modo cabo (splitscreen_cartridge_gravar)
 *   --gravacao ARQ     botões de cada quadro tirados de uma partida gravada no app (quadros.txt de
 *                      "setprop debug.cartridge.gravar"; o roteiro é ignorado); use com
 *                      --carregar entrada-<quadro>.bin para refazer a partida e comparar os resumos
 * Como o motor do app: o dono salva o estado, lê o save e recarrega o próprio estado; o convidado
 * escreve o save do dono e depois carrega o estado.
 * Roteiro: uma linha por botão, "<de> <até> <porta 1-4> <BOTÕES>", BOTÕES separados por vírgula
 *   (A,B,START,SELECT,UP,DOWN,LEFT,RIGHT,L,R); quadros contados como no dono. # comenta.
 * Saída: <saida>.txt com "quadro resumo_ram [resumo_estado]" por quadro.
 */
#include <dlfcn.h>
#include <stdarg.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "libretro.h"

#define MAX_LINHAS 512
#define MAX_PORTAS 4

struct linha {
	long de, ate;
	unsigned porta;
	uint16_t botoes;
};

static struct linha roteiro[MAX_LINHAS];
static int nLinhas;
static long quadroAtual; /* quadro na linha do tempo do dono */
static bool comBotoes = true;
static uint16_t (*gravados)[MAX_PORTAS]; /* --gravacao: botões por quadro, a partir de gravadosDe */
static long gravadosDe, nGravados;
static int carregarVezes = 1;
static const char* jogadores = "2";
static const char* foco = "1";
static char audio[16] = "player 1";
static const char* layout = "auto";
static bool mostrarLog = false;
static const char* pastaSave = "/data/local/tmp/cabo-teste";

/* --opcao-em: opções do núcleo que passam a valer num quadro */
#define MAX_OPCOES 8
static struct { long quadro; char chave[64]; const char* valor; } opcoes[MAX_OPCOES];
static int nOpcoes;

static void lerOpcao(const char* v) {
	char* fim;
	long k = strtol(v, &fim, 10);
	const char* igual = strchr(fim, '=');
	while (*fim == ' ') ++fim;
	if (nOpcoes >= MAX_OPCOES || fim == v || !igual || (size_t) (igual - fim) >= sizeof(opcoes[0].chave)) {
		fprintf(stderr, "--opcao-em inválida: %s\n", v);
		exit(2);
	}
	opcoes[nOpcoes].quadro = k;
	memcpy(opcoes[nOpcoes].chave, fim, (size_t) (igual - fim));
	opcoes[nOpcoes].chave[igual - fim] = 0;
	opcoes[nOpcoes].valor = igual + 1;
	++nOpcoes;
}

/* --direto-em: chamadas diretas ao núcleo depois de um quadro */
static struct { long quadro; unsigned gba; char tipo[16]; const char* arq; } diretos[MAX_OPCOES];
static int nDiretos;

static void lerDireto(const char* v) {
	char tipo[16];
	long k;
	unsigned gba;
	int usados = 0;
	if (nDiretos >= MAX_OPCOES || sscanf(v, "%ld %u %15s %n", &k, &gba, tipo, &usados) != 3 || !usados || !v[usados]) {
		fprintf(stderr, "--direto-em inválida: %s\n", v);
		exit(2);
	}
	diretos[nDiretos].quadro = k;
	diretos[nDiretos].gba = gba;
	strcpy(diretos[nDiretos].tipo, tipo);
	diretos[nDiretos].arq = v + usados;
	++nDiretos;
}

static const void* video;
static unsigned videoW, videoH;
static size_t videoPitch;

/* ---- núcleo ---- */

static void (*core_set_environment)(retro_environment_t);
static void (*core_set_video_refresh)(retro_video_refresh_t);
static void (*core_set_audio_sample)(retro_audio_sample_t);
static void (*core_set_audio_sample_batch)(retro_audio_sample_batch_t);
static void (*core_set_input_poll)(retro_input_poll_t);
static void (*core_set_input_state)(retro_input_state_t);
static void (*core_init)(void);
static bool (*core_load_game)(const struct retro_game_info*);
static void (*core_run)(void);
static size_t (*core_serialize_size)(void);
static bool (*core_serialize)(void*, size_t);
static bool (*core_unserialize)(const void*, size_t);
static void* (*core_get_memory_data)(unsigned);
static bool (*direto_load)(unsigned, int, const void*, size_t);
static bool (*direto_dump)(unsigned, void**, size_t*, void**, size_t*);
static void (*direto_free)(void*);
static bool (*direto_rom)(unsigned, const void*, size_t);

/* --rom-gba: ROMs que o convidado troca antes de carregar o estado do dono */
static struct { unsigned gba; const char* arq; } romsConvidado[4];
static int nRomsConvidado;
static size_t (*core_get_memory_size)(unsigned);

static void* simbolo(void* lib, const char* nome) {
	void* s = dlsym(lib, nome);
	if (!s) {
		fprintf(stderr, "sem o símbolo %s\n", nome);
		exit(2);
	}
	return s;
}

static void logCore(enum retro_log_level level, const char* fmt, ...) {
	(void) level;
	if (!mostrarLog) return;
	va_list args;
	va_start(args, fmt);
	fputs("[núcleo] ", stderr);
	vfprintf(stderr, fmt, args);
	va_end(args);
}

static const char* variavel(const char* chave) {
	const char* achada = NULL;
	for (int i = 0; i < nOpcoes; ++i) {
		if (!strcmp(chave, opcoes[i].chave) && quadroAtual >= opcoes[i].quadro) achada = opcoes[i].valor;
	}
	if (achada) return achada;
	if (!strcmp(chave, "splitscreen_players")) return jogadores;
	if (!strcmp(chave, "splitscreen_layout")) return layout;
	if (!strcmp(chave, "splitscreen_focus_player")) return foco;
	if (!strcmp(chave, "splitscreen_audio")) return audio;
	if (!strcmp(chave, "splitscreen_overlays")) return "off";
	if (!strcmp(chave, "splitscreen_fs_assist")) return "off";
	if (!strcmp(chave, "splitscreen_audio_low_pass")) return "on";
	if (!strcmp(chave, "splitscreen_audio_limiter")) return "on";
	return NULL;
}

static bool ambiente(unsigned cmd, void* data) {
	switch (cmd) {
	case RETRO_ENVIRONMENT_GET_LOG_INTERFACE:
		((struct retro_log_callback*) data)->log = logCore;
		return true;
	case RETRO_ENVIRONMENT_SET_PIXEL_FORMAT:
		return *(const enum retro_pixel_format*) data == RETRO_PIXEL_FORMAT_RGB565;
	case RETRO_ENVIRONMENT_GET_VARIABLE: {
		struct retro_variable* v = data;
		v->value = variavel(v->key);
		return v->value != NULL;
	}
	case RETRO_ENVIRONMENT_GET_VARIABLE_UPDATE:
		*(bool*) data = false;
		return true;
	case RETRO_ENVIRONMENT_GET_SYSTEM_DIRECTORY:
	case RETRO_ENVIRONMENT_GET_SAVE_DIRECTORY:
		*(const char**) data = pastaSave;
		return true;
	case RETRO_ENVIRONMENT_GET_CORE_OPTIONS_VERSION:
		*(unsigned*) data = 0;
		return true;
	case RETRO_ENVIRONMENT_SET_VARIABLES:
	case RETRO_ENVIRONMENT_SET_INPUT_DESCRIPTORS:
	case RETRO_ENVIRONMENT_SET_SUBSYSTEM_INFO:
	case RETRO_ENVIRONMENT_SET_SYSTEM_AV_INFO:
	case RETRO_ENVIRONMENT_SET_GEOMETRY:
	case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_DISPLAY:
		return true;
	default:
		return false;
	}
}

static void videoCb(const void* data, unsigned w, unsigned h, size_t pitch) {
	if (data) {
		video = data;
		videoW = w;
		videoH = h;
		videoPitch = pitch;
	}
}

static void audioCb(int16_t l, int16_t r) {
	(void) l;
	(void) r;
}

static size_t audioLoteCb(const int16_t* data, size_t frames) {
	(void) data;
	return frames;
}

static void pollCb(void) {}

static int16_t entradaCb(unsigned port, unsigned device, unsigned index, unsigned id) {
	(void) index;
	if (!comBotoes || device != RETRO_DEVICE_JOYPAD || id >= 16) return 0;
	if (gravados) {
		long i = quadroAtual - gravadosDe;
		return port < MAX_PORTAS && i >= 0 && i < nGravados ? (gravados[i][port] >> id) & 1 : 0;
	}
	for (int i = 0; i < nLinhas; ++i) {
		const struct linha* l = &roteiro[i];
		if (l->porta == port + 1 && quadroAtual >= l->de && quadroAtual <= l->ate && (l->botoes >> id) & 1) {
			return 1;
		}
	}
	return 0;
}

/* Carrega o estado carregarVezes vezes seguidas (--carregar-vezes). */
static bool carregarEstado(const void* dados, size_t n) {
	for (int i = 0; i < carregarVezes; ++i) {
		if (!core_unserialize(dados, n)) return false;
	}
	return true;
}

/* ---- partida gravada no app (Netplay::record) ---- */

static void lerGravacao(const char* arquivo) {
	FILE* f = fopen(arquivo, "r");
	if (!f) {
		perror(arquivo);
		exit(2);
	}
	long cap = 0;
	char texto[256];
	while (fgets(texto, sizeof(texto), f)) {
		unsigned long q;
		unsigned b[MAX_PORTAS];
		if (sscanf(texto, "%lu %x %x %x %x", &q, &b[0], &b[1], &b[2], &b[3]) != 5) continue;
		if (!gravados) gravadosDe = (long) q;
		long i = (long) q - gravadosDe;
		if (i < 0) continue;
		if (i >= cap) {
			long novo = cap ? cap * 2 : 4096;
			while (novo <= i) novo *= 2;
			gravados = realloc(gravados, (size_t) novo * sizeof(*gravados));
			memset(gravados + cap, 0, (size_t) (novo - cap) * sizeof(*gravados));
			cap = novo;
		}
		for (int p = 0; p < MAX_PORTAS; ++p) gravados[i][p] = (uint16_t) b[p];
		if (i + 1 > nGravados) nGravados = i + 1;
	}
	fclose(f);
	fprintf(stderr, "gravação: quadros %ld a %ld\n", gravadosDe, gravadosDe + nGravados - 1);
}

/* ---- roteiro ---- */

static uint16_t botoesDe(char* lista) {
	static const struct { const char* nome; unsigned id; } nomes[] = {
		{ "B", RETRO_DEVICE_ID_JOYPAD_B }, { "SELECT", RETRO_DEVICE_ID_JOYPAD_SELECT },
		{ "START", RETRO_DEVICE_ID_JOYPAD_START }, { "UP", RETRO_DEVICE_ID_JOYPAD_UP },
		{ "DOWN", RETRO_DEVICE_ID_JOYPAD_DOWN }, { "LEFT", RETRO_DEVICE_ID_JOYPAD_LEFT },
		{ "RIGHT", RETRO_DEVICE_ID_JOYPAD_RIGHT }, { "A", RETRO_DEVICE_ID_JOYPAD_A },
		{ "L", RETRO_DEVICE_ID_JOYPAD_L }, { "R", RETRO_DEVICE_ID_JOYPAD_R },
	};
	uint16_t botoes = 0;
	char* resto = NULL;
	for (char* nome = strtok_r(lista, ",", &resto); nome; nome = strtok_r(NULL, ",", &resto)) {
		bool achou = false;
		for (size_t i = 0; i < sizeof(nomes) / sizeof(*nomes); ++i) {
			if (!strcmp(nome, nomes[i].nome)) {
				botoes |= 1u << nomes[i].id;
				achou = true;
			}
		}
		if (!achou) {
			fprintf(stderr, "botão desconhecido no roteiro: %s\n", nome);
			exit(2);
		}
	}
	return botoes;
}

static void lerRoteiro(const char* arquivo) {
	FILE* f = fopen(arquivo, "r");
	if (!f) {
		perror(arquivo);
		exit(2);
	}
	char texto[256];
	while (fgets(texto, sizeof(texto), f)) {
		char* c = strchr(texto, '#');
		if (c) *c = 0;
		long de, ate;
		unsigned porta;
		char lista[128];
		if (sscanf(texto, "%ld %ld %u %127s", &de, &ate, &porta, lista) != 4) continue;
		if (nLinhas == MAX_LINHAS || porta < 1 || porta > MAX_PORTAS) {
			fprintf(stderr, "roteiro inválido: %s", texto);
			exit(2);
		}
		roteiro[nLinhas++] = (struct linha) { de, ate, porta, botoesDe(lista) };
	}
	fclose(f);
}

/* ---- resumos, fotos e estado ---- */

/* O resumo da RAM do netplay do app (Netplay::hash): FNV-1a de 8 em 8 bytes, para comparar com
 * as partidas gravadas. */
static uint64_t resumoNetplay(const void* data, size_t size) {
	const uint8_t* p = data;
	uint64_t h = 1469598103934665603ULL;
	size_t i = 0;
	for (; i + 8 <= size; i += 8) {
		uint64_t w;
		memcpy(&w, p + i, 8);
		h ^= w;
		h *= 1099511628211ULL;
	}
	for (; i < size; ++i) {
		h ^= p[i];
		h *= 1099511628211ULL;
	}
	return h;
}

static uint64_t fnv(const void* data, size_t size) {
	const uint8_t* p = data;
	uint64_t h = 1469598103934665603ULL;
	for (size_t i = 0; i < size; ++i) {
		h ^= p[i];
		h *= 1099511628211ULL;
	}
	return h;
}

static uint64_t resumoRam(void) {
	void* ram = core_get_memory_data(RETRO_MEMORY_SYSTEM_RAM);
	size_t size = core_get_memory_size(RETRO_MEMORY_SYSTEM_RAM);
	return ram && size ? resumoNetplay(ram, size) : 0;
}

static void escreverSave(const uint8_t* dados, size_t n) {
	size_t size = core_get_memory_size(RETRO_MEMORY_SAVE_RAM);
	uint8_t* save = core_get_memory_data(RETRO_MEMORY_SAVE_RAM);
	if (!save || !size) return;
	memset(save, 0, size);
	memcpy(save, dados, n < size ? n : size);
}

static uint8_t* estado(size_t* size) {
	*size = core_serialize_size();
	uint8_t* buf = calloc(1, *size);
	if (!buf || !core_serialize(buf, *size)) {
		fprintf(stderr, "o núcleo não salvou o estado\n");
		exit(3);
	}
	return buf;
}

static void foto(const char* saida, long quadro) {
	if (!video) return;
	char nome[512];
	snprintf(nome, sizeof(nome), "%s-%06ld.ppm", saida, quadro);
	FILE* f = fopen(nome, "wb");
	if (!f) return;
	fprintf(f, "P6\n%u %u\n255\n", videoW, videoH);
	for (unsigned y = 0; y < videoH; ++y) {
		const uint16_t* linha = (const uint16_t*) ((const uint8_t*) video + y * videoPitch);
		for (unsigned x = 0; x < videoW; ++x) {
			uint16_t c = linha[x];
			uint8_t rgb[3] = { (uint8_t) ((c >> 11) << 3), (uint8_t) (((c >> 5) & 63) << 2), (uint8_t) ((c & 31) << 3) };
			fwrite(rgb, 1, 3, f);
		}
	}
	fclose(f);
}

static bool naLista(const char* lista, long quadro) {
	if (!lista) return false;
	char copia[1024];
	snprintf(copia, sizeof(copia), "%s", lista);
	char* resto = NULL;
	for (char* t = strtok_r(copia, ",", &resto); t; t = strtok_r(NULL, ",", &resto)) {
		if (atol(t) == quadro) return true;
	}
	return false;
}

static void* lerArquivo(const char* nome, size_t* size) {
	FILE* f = fopen(nome, "rb");
	if (!f) {
		perror(nome);
		exit(2);
	}
	fseek(f, 0, SEEK_END);
	*size = (size_t) ftell(f);
	fseek(f, 0, SEEK_SET);
	void* buf = malloc(*size);
	if (!buf || fread(buf, 1, *size, f) != *size) {
		fprintf(stderr, "não li %s\n", nome);
		exit(2);
	}
	fclose(f);
	return buf;
}

int main(int argc, char** argv) {
	if (argc < 5) {
		fprintf(stderr, "uso: %s <nucleo.so> <rom.gba> <roteiro> <saida> [opções]\n", argv[0]);
		return 2;
	}
	const char *nucleo = argv[1], *rom = argv[2], *saida = argv[4];
	long ramEm = -1;
	long quadros = 600, salvarEm = -1, antes = 0, fotosCada = 0, estadoCada = 0;
	const char *carregar = NULL, *arqEstado = NULL, *fotos = NULL, *srm = NULL, *carregarCru = NULL;
	for (int i = 5; i + 1 < argc; i += 2) {
		const char *op = argv[i], *v = argv[i + 1];
		if (!strcmp(op, "--quadros")) quadros = atol(v);
		else if (!strcmp(op, "--jogadores")) jogadores = v;
		else if (!strcmp(op, "--salvar-em")) salvarEm = atol(v);
		else if (!strcmp(op, "--carregar")) carregar = v;
		else if (!strcmp(op, "--antes")) antes = atol(v);
		else if (!strcmp(op, "--estado")) arqEstado = v;
		else if (!strcmp(op, "--fotos")) fotos = v;
		else if (!strcmp(op, "--fotos-cada")) fotosCada = atol(v);
		else if (!strcmp(op, "--estado-cada")) estadoCada = atol(v);
		else if (!strcmp(op, "--foco")) {
			foco = v;
			snprintf(audio, sizeof(audio), "player %s", v);
		} else if (!strcmp(op, "--layout")) layout = v;
		else if (!strcmp(op, "--log")) mostrarLog = atoi(v) != 0;
		else if (!strcmp(op, "--srm")) srm = v;
		else if (!strcmp(op, "--gravacao")) lerGravacao(v);
		else if (!strcmp(op, "--ram-em")) ramEm = atol(v);
		else if (!strcmp(op, "--carregar-vezes")) carregarVezes = atoi(v);
		else if (!strcmp(op, "--opcao-em")) lerOpcao(v);
		else if (!strcmp(op, "--carregar-cru")) carregarCru = v;
		else if (!strcmp(op, "--direto-em")) lerDireto(v);
		else if (!strcmp(op, "--rom-gba")) {
			int usados = 0;
			unsigned gba = 0;
			if (nRomsConvidado >= 4 || sscanf(v, "%u %n", &gba, &usados) < 1 || !usados) {
				fprintf(stderr, "--rom-gba inválida: %s\n", v);
				return 2;
			}
			romsConvidado[nRomsConvidado].gba = gba;
			romsConvidado[nRomsConvidado].arq = v + usados;
			++nRomsConvidado;
		}
		else {
			fprintf(stderr, "opção desconhecida: %s\n", op);
			return 2;
		}
	}
	lerRoteiro(argv[3]);

	void* lib = dlopen(nucleo, RTLD_NOW | RTLD_LOCAL);
	if (!lib) {
		fprintf(stderr, "dlopen: %s\n", dlerror());
		return 2;
	}
	core_set_environment = simbolo(lib, "retro_set_environment");
	core_set_video_refresh = simbolo(lib, "retro_set_video_refresh");
	core_set_audio_sample = simbolo(lib, "retro_set_audio_sample");
	core_set_audio_sample_batch = simbolo(lib, "retro_set_audio_sample_batch");
	core_set_input_poll = simbolo(lib, "retro_set_input_poll");
	core_set_input_state = simbolo(lib, "retro_set_input_state");
	core_init = simbolo(lib, "retro_init");
	core_load_game = simbolo(lib, "retro_load_game");
	core_run = simbolo(lib, "retro_run");
	core_serialize_size = simbolo(lib, "retro_serialize_size");
	core_serialize = simbolo(lib, "retro_serialize");
	core_unserialize = simbolo(lib, "retro_unserialize");
	core_get_memory_data = simbolo(lib, "retro_get_memory_data");
	if (nDiretos || nRomsConvidado) {
		direto_load = simbolo(lib, "cartridge_splitscreen_load");
		direto_dump = simbolo(lib, "cartridge_splitscreen_dump");
		direto_free = simbolo(lib, "cartridge_splitscreen_free");
		direto_rom = simbolo(lib, "cartridge_splitscreen_rom");
	}
	core_get_memory_size = simbolo(lib, "retro_get_memory_size");

	core_set_environment(ambiente);
	core_init();
	core_set_video_refresh(videoCb);
	core_set_audio_sample(audioCb);
	core_set_audio_sample_batch(audioLoteCb);
	core_set_input_poll(pollCb);
	core_set_input_state(entradaCb);

	size_t romSize;
	void* romData = lerArquivo(rom, &romSize);
	struct retro_game_info jogo = { rom, romData, romSize, NULL };
	if (!core_load_game(&jogo)) {
		fprintf(stderr, "o núcleo não carregou a ROM\n");
		return 3;
	}

	if (srm) {
		size_t n;
		uint8_t* dados = lerArquivo(srm, &n);
		escreverSave(dados, n);
		free(dados);
	}

	quadroAtual = 0;
	if (carregarCru) {
		size_t size;
		uint8_t* dados = lerArquivo(carregarCru, &size);
		if (!core_unserialize(dados, size)) {
			fprintf(stderr, "o núcleo não carregou o estado cru (%zu bytes)\n", size);
			return 3;
		}
		free(dados);
		fprintf(stderr, "estado cru carregado (%zu bytes)\n", size);
	}
	if (carregar) {
		/* Convidado: roda por conta própria, sem botões, e então carrega o estado do dono. */
		comBotoes = false;
		for (long i = 0; i < antes; ++i) core_run();
		comBotoes = true;
		for (int r = 0; r < nRomsConvidado; ++r) {
			size_t romSize;
			uint8_t* rom = lerArquivo(romsConvidado[r].arq, &romSize);
			bool ok = rom && romSize && direto_rom(romsConvidado[r].gba, rom, romSize);
			free(rom);
			fprintf(stderr, "convidado: ROM %s no GBA %u: %s\n", romsConvidado[r].arq, romsConvidado[r].gba, ok ? "ok" : "erro");
			if (!ok) return 3;
		}
		size_t size;
		uint8_t* dados = lerArquivo(carregar, &size);
		if (size < 16) return 3;
		int64_t k;
		uint64_t n;
		memcpy(&k, dados, 8);
		memcpy(&n, dados + 8, 8);
		if (16 + n > size) return 3;
		escreverSave(dados + 16 + n, size - 16 - n);
		if (!carregarEstado(dados + 16, n)) {
			fprintf(stderr, "o núcleo não carregou o estado\n");
			return 3;
		}
		quadroAtual = (long) k;
		free(dados);
		fprintf(stderr, "convidado: %ld quadros sozinho, estado do quadro %ld carregado\n", antes, quadroAtual);
	}

	char nome[512];
	snprintf(nome, sizeof(nome), "%s.txt", saida);
	FILE* resumos = fopen(nome, "w");
	if (!resumos) {
		perror(nome);
		return 2;
	}
	for (; quadroAtual < quadros;) {
		core_run();
		long q = quadroAtual; /* quadro que acabou de rodar */
		fprintf(resumos, "%ld %016llx", q, (unsigned long long) resumoRam());
		if (estadoCada > 0 && q % estadoCada == 0) {
			size_t size;
			uint8_t* buf = estado(&size);
			fprintf(resumos, " %016llx", (unsigned long long) fnv(buf, size));
			free(buf);
		}
		fputc('\n', resumos);
		if (naLista(fotos, q) || (fotosCada > 0 && q % fotosCada == 0)) foto(saida, q);
		if (q == ramEm) {
			char arq[512];
			snprintf(arq, sizeof(arq), "%s-ram-%ld.bin", saida, q);
			FILE* f = fopen(arq, "wb");
			const void* ram = core_get_memory_data(RETRO_MEMORY_SYSTEM_RAM);
			size_t n = core_get_memory_size(RETRO_MEMORY_SYSTEM_RAM);
			if (f && ram) fwrite(ram, 1, n, f);
			if (f) fclose(f);
		}
		++quadroAtual;
		for (int d = 0; d < nDiretos; ++d) {
			if (diretos[d].quadro != q) continue;
			bool ok;
			if (!strcmp(diretos[d].tipo, "gravar")) {
				void *st = NULL, *sv = NULL;
				size_t stSize = 0, svSize = 0;
				ok = direto_dump(diretos[d].gba, &st, &stSize, &sv, &svSize);
				char arq[512];
				snprintf(arq, sizeof(arq), "%s.srm", diretos[d].arq);
				FILE* f1 = ok ? fopen(diretos[d].arq, "wb") : NULL;
				FILE* f2 = ok ? fopen(arq, "wb") : NULL;
				ok = f1 && f2 && fwrite(st, 1, stSize, f1) == stSize && fwrite(sv, 1, svSize, f2) == svSize;
				if (f1) fclose(f1);
				if (f2) fclose(f2);
				direto_free(st);
				direto_free(sv);
				fprintf(stderr, "direto: GBA %u gravado no quadro %ld: %s (estado %zu, save %zu bytes)\n",
				        diretos[d].gba, q, ok ? "ok" : "erro", stSize, svSize);
			} else {
				size_t size = 0;
				uint8_t* dados = NULL;
				FILE* f = fopen(diretos[d].arq, "rb");
				if (f) {
					fseek(f, 0, SEEK_END);
					size = (size_t) ftell(f);
					fseek(f, 0, SEEK_SET);
					dados = malloc(size ? size : 1);
					if (fread(dados, 1, size, f) != size) size = 0;
					fclose(f);
				}
				if (!strcmp(diretos[d].tipo, "rom")) {
					ok = dados && size && direto_rom(diretos[d].gba, dados, size);
				} else {
					ok = dados && size && direto_load(diretos[d].gba, strcmp(diretos[d].tipo, "save") ? 0 : 1, dados, size);
				}
				free(dados);
				fprintf(stderr, "direto: %s no GBA %u no quadro %ld: %s\n", diretos[d].tipo, diretos[d].gba, q, ok ? "ok" : "erro");
			}
		}
		if (q == salvarEm && arqEstado) {
			/* Dono: o estado depois do quadro K; o convidado segue do quadro K + 1. */
			size_t size;
			uint8_t* buf = estado(&size);
			size_t saveSize = core_get_memory_size(RETRO_MEMORY_SAVE_RAM);
			const uint8_t* save = core_get_memory_data(RETRO_MEMORY_SAVE_RAM);
			FILE* f = fopen(arqEstado, "wb");
			int64_t k = quadroAtual;
			uint64_t n = size;
			if (!f || fwrite(&k, 8, 1, f) != 1 || fwrite(&n, 8, 1, f) != 1 || fwrite(buf, 1, size, f) != size ||
			    (save && saveSize && fwrite(save, 1, saveSize, f) != saveSize)) {
				fprintf(stderr, "não gravei o estado\n");
				return 3;
			}
			fclose(f);
			if (!carregarEstado(buf, size)) { /* o dono também recarrega, como no app */
				fprintf(stderr, "o dono não recarregou o estado\n");
				return 3;
			}
			free(buf);
			fprintf(stderr, "dono: estado do quadro %ld gravado (%zu bytes)\n", q, size);
		}
	}
	fclose(resumos);
	fprintf(stderr, "fim no quadro %ld\n", quadroAtual);
	return 0;
}
