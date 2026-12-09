# TCP File Transfer (Java)

Aplicação cliente-servidor desenvolvida em **Java** para transferência de arquivos em rede local utilizando o protocolo **TCP**, programação com **Sockets**, **Multithreading** e interface gráfica em **Java Swing**.

---

## Objetivo e Finalidade

O projeto demonstra na prática como funciona a comunicação em rede orientada à conexão (TCP/IP) entre um servidor central e múltiplos clientes simultâneos. Com ele, é possível compartilhar arquivos entre diretórios ou computadores conectados na mesma rede sem depender de serviços externos.

### Principais Funcionalidades
- **Transferência via TCP:** Garante entrega confiável e ordenada dos bytes dos arquivos enviados e recebidos.
- **Servidor Multithread:** Cada cliente que se conecta é atendido em uma `Thread` independente, permitindo múltiplas conexões simultâneas com identificação por ID.
- **Interface Gráfica (Java Swing):** Janela intuitiva no cliente para visualizar os arquivos disponíveis no servidor, selecionar com duplo clique, fazer **Upload** e realizar **Download**.
- **Configuração via Linha de Comando:** Permite definir pastas de trabalho, endereço IP do servidor e porta de comunicação de forma flexível.

---

## Estrutura do Projeto

```text
tcp-file-transfer/
├── src/
│   ├── TCPServer.java      # Código do servidor TCP multithread
│   └── TCPClient.java      # Código do cliente com interface gráfica Swing
├── server-files/           # Diretório padrão de arquivos do servidor
├── client-files/           # Diretório padrão de arquivos do cliente
├── .gitignore              # Arquivos ignorados pelo Git (compilados e pastas de teste)
└── README.md               # Documentação do projeto
```

---

## Pré-requisitos

Para compilar e executar este projeto, você precisa ter instalado:

- **Java Development Kit (JDK)** — versão 17 ou superior (testado com Eclipse Temurin JDK 25).
- **Variável de ambiente `PATH`** configurada com o diretório `bin` do JDK.
- **VS Code** (opcional, com o pacote *Extension Pack for Java*) ou qualquer terminal de comando.

Verifique se o Java está configurado corretamente executando no terminal:

```bash
java -version
javac -version
```

---

## Como Executar

### 1. Clonar o repositório
```bash
git clone https://github.com/seu-usuario/tcp-file-transfer.git
cd tcp-file-transfer
```

### 2. Compilar os arquivos Java
Na raiz do projeto, execute o comando abaixo para gerar os arquivos `.class` dentro da pasta `out`:

```bash
javac -d out src/TCPServer.java src/TCPClient.java
```

### 3. Iniciar o Servidor
Abra um terminal e inicie o servidor informando o diretório onde os arquivos ficarão armazenados (e, opcionalmente, a porta desejada — padrão `3333`):

```bash
# Usando a porta padrão (3333)
java -cp out TCPServer server-files

# Ou especificando uma porta personalizada
java -cp out TCPServer server-files 4444
```

### 4. Iniciar o Cliente
Abra um segundo terminal e execute o cliente informando o diretório local do cliente:

```bash
# Conectando localmente (localhost) na porta padrão (3333)
java -cp out TCPClient client-files

# Conectando a outro computador na rede local (informando IP e porta)
java -cp out TCPClient client-files 192.168.1.10 3333
```

---

## Como Utilizar a Interface

1. **Upload:** Coloque o arquivo desejado dentro da pasta `client-files/`, digite o nome exato dele (ex.: `documento.pdf`) no campo **Nome do arquivo** da janela **TCP CLIENT** e clique em **Upload**.
2. **Download:** Dê um **duplo clique** sobre qualquer arquivo exibido na lista do servidor (ou digite o nome no campo) e clique em **Download**. O arquivo será salvo automaticamente dentro de `client-files/`.

---

## Tecnologias Utilizadas

- **Java SE** (`java.net.Socket`, `java.net.ServerSocket`, `java.io`, `java.nio.file`)
- **Java Swing / AWT** (`javax.swing`, `java.awt`)
- **Multithreading** (`java.lang.Thread`)

---

## Licença

Projeto desenvolvido para fins de estudo e aprendizado em redes de computadores e programação Java.