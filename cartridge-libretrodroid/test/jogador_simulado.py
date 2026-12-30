# Cartridge (GPLv3): jogador de mentira para testar o jogo com amigos (netplay.cpp) sem um
# segundo celular. Fala o mesmo protocolo do motor, mas não roda jogo nenhum.
#
#   convidado: entra numa partida de verdade e aperta botões (de 30 em 30 quadros, por padrão)
#     python jogador_simulado.py convidado 127.0.0.1 55435 "md/Streets of Rage 3 (USA)" --segundos 60 --estado estado.bin
#   dono: abre uma partida com um estado salvo (o --estado de um convidado) para um aparelho entrar
#     python jogador_simulado.py dono 55436 "md/Streets of Rage 3 (USA)" estado.bin --segundos 60
import argparse
import socket
import struct
import threading
import time

PROTOCOLO = 3
HELLO, WELCOME, REJECT, INPUT, FRAME, HASH, DESYNC, PING, PONG = range(1, 10)
DELAY = 4  # a margem que o dono simulado manda (o dono de verdade mede a rede)
ERROS = {1: "porta ocupada", 2: "não achou", 3: "conexão caiu", 4: "outro jogo", 5: "partida cheia",
         6: "outra versão", 7: "estado não carregou"}


def enviar(s, tipo, dados):
    s.sendall(struct.pack("<BI", tipo, len(dados)) + dados)


def ler_tudo(s, n):
    partes = []
    while n > 0:
        parte = s.recv(n)
        if not parte:
            raise ConnectionError("conexão fechada")
        partes.append(parte)
        n -= len(parte)
    return b"".join(partes)


def ler(s):
    tipo, tamanho = struct.unpack("<BI", ler_tudo(s, 5))
    return tipo, ler_tudo(s, tamanho)


def pad(botoes):
    return struct.pack("<Hhhhh", botoes, 0, 0, 0, 0)


def botoes_no_quadro(quadro, botao):
    # Aperta o botão por 5 quadros a cada 30.
    return (1 << botao) if quadro % 30 < 5 else 0


def conectar(endereco, porta):
    s = socket.create_connection((endereco, porta), timeout=30)
    s.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
    s.settimeout(120)
    return s


def convidado(a):
    s = conectar(a.endereco, a.porta)
    jogo = a.jogo.encode()
    enviar(s, HELLO, struct.pack("<II", PROTOCOLO, len(jogo)) + jogo)
    while True:
        tipo, dados = ler(s)
        if tipo == PING:  # o dono mede a rede antes de dar a vaga
            enviar(s, PONG, dados)
            continue
        break
    if tipo == REJECT:
        motivo = struct.unpack("<i", dados[:4])[0]
        print(f"RECUSADO: {ERROS.get(motivo, motivo)}")
        return
    vaga, quadro, margem = struct.unpack("<iII", dados[:12])
    tamanho = struct.unpack("<I", dados[12:16])[0]
    estado = dados[16:16 + tamanho]
    print(f"entrou como jogador {vaga + 1} no quadro {quadro}, margem de {margem} quadros (estado {tamanho} bytes)")
    if a.estado:
        open(a.estado, "wb").write(estado)

    fim = time.time() + a.segundos
    feitos, hashes, jogando = 0, 0, set()
    while time.time() < fim:
        enviar(s, INPUT, struct.pack("<I", quadro + margem) + pad(botoes_no_quadro(quadro + margem, a.botao)))
        while True:
            tipo, dados = ler(s)
            if tipo == FRAME:
                numero = struct.unpack("<I", dados[:4])[0]
                jogando.add(dados[5 + 4 * 10])
                if numero == quadro:
                    break
            elif tipo == HASH:
                hashes += 1
        quadro += 1
        feitos += 1
        if feitos % 600 == 0:
            print(f"  jogador {vaga + 1}: {feitos} quadros, máscaras vistas {sorted(jogando)}")
    print(f"jogador {vaga + 1}: {feitos} quadros em {a.segundos} s ({feitos / a.segundos:.0f} por segundo), "
          f"{hashes} conferências, quem jogou (máscaras): {sorted(jogando)}")
    s.close()


def dono(a):
    estado = open(a.estado, "rb").read()
    servidor = socket.socket()
    servidor.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    servidor.bind(("0.0.0.0", a.porta))
    servidor.listen(1)
    print(f"partida simulada na porta {a.porta}, esperando...")
    s, _ = servidor.accept()
    s.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
    tipo, dados = ler(s)
    versao, tamanho = struct.unpack("<II", dados[:8])
    pedido = dados[8:8 + tamanho].decode()
    print(f"pedido: versão {versao}, jogo {pedido!r}")
    if pedido != a.jogo:
        enviar(s, REJECT, struct.pack("<i", 4))
        print("recusou: outro jogo")
        return
    enviar(s, WELCOME, struct.pack("<iII", 1, 0, DELAY) + struct.pack("<I", len(estado)) + estado + struct.pack("<I", 0))

    entradas = {}
    cond = threading.Condition()
    vivo = [True]

    def receber():
        try:
            while True:
                tipo, dados = ler(s)
                if tipo == INPUT:
                    q = struct.unpack("<I", dados[:4])[0]
                    with cond:
                        entradas[q] = dados[4:14]
                        cond.notify_all()
                elif tipo == DESYNC:
                    print("o aparelho avisou DESSINCRONIA no quadro", struct.unpack("<I", dados[:4])[0])
        except Exception as e:
            print("leitura parou:", e)
        finally:
            vivo[0] = False
            with cond:
                cond.notify_all()

    threading.Thread(target=receber, daemon=True).start()
    fim = time.time() + a.segundos
    quadro = 0
    while time.time() < fim and vivo[0]:
        convidado_pad = pad(0)
        if quadro >= DELAY:
            with cond:
                while quadro not in entradas and vivo[0]:
                    cond.wait(1)
                convidado_pad = entradas.pop(quadro, pad(0))
        quadro_pad = pad(botoes_no_quadro(quadro, a.botao))
        enviar(s, FRAME, struct.pack("<IB", quadro, 4) + quadro_pad + convidado_pad + pad(0) + pad(0) + bytes([0b11]))
        quadro += 1
        time.sleep(1 / 60)
    print(f"dono simulado: {quadro} quadros")
    s.close()


p = argparse.ArgumentParser()
sub = p.add_subparsers(dest="papel", required=True)
c = sub.add_parser("convidado")
c.add_argument("endereco")
c.add_argument("porta", type=int)
c.add_argument("jogo")
c.add_argument("--segundos", type=float, default=30)
c.add_argument("--botao", type=int, default=0, help="número do botão no libretro (0 = B, 3 = START)")
c.add_argument("--estado", help="guarda aqui o estado recebido")
d = sub.add_parser("dono")
d.add_argument("porta", type=int)
d.add_argument("jogo")
d.add_argument("estado")
d.add_argument("--segundos", type=float, default=30)
d.add_argument("--botao", type=int, default=3)
a = p.parse_args()
convidado(a) if a.papel == "convidado" else dono(a)
