import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class TCPServer {
    private static final int DEFAULT_PORT = 3333;

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Informe o diretorio do servidor como primeiro argumento. Ex: java TCPServer server-files");
            return;
        }

        String serverDirectory = args[0];
        int port = DEFAULT_PORT;

        if (args.length >= 2) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException ex) {
                System.out.println("Porta invalida. Usando a porta padrao " + DEFAULT_PORT + ".");
            }
        }

        Path dirPath = Paths.get(serverDirectory);
        try {
            Files.createDirectories(dirPath);
        } catch (Exception ex) {
            System.out.println("Erro ao criar diretorio do servidor: " + ex.getMessage());
            return;
        }

        int clientId = 1;
        System.out.println("Servidor iniciado na porta " + port + "...");
        System.out.println("Diretorio do servidor: " + dirPath.toAbsolutePath());

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            while (true) {
                Socket connectionSocket = serverSocket.accept();
                String hostName = connectionSocket.getInetAddress().getHostName();
                System.out.println("Cliente ID " + clientId + " conectado de " + hostName + "...");

                ClientHandler handler = new ClientHandler(connectionSocket, clientId, dirPath);
                clientId++;
                handler.start();
            }
        } catch (Exception ex) {
            System.out.println("Erro no servidor: " + ex.getMessage());
        }
    }
}

class ClientHandler extends Thread {
    private static final int BUFFER_SIZE = 65536;

    private final Socket connectionSocket;
    private final int clientId;
    private final Path serverDirPath;

    public ClientHandler(Socket socket, int id, Path directoryPath) {
        this.connectionSocket = socket;
        this.clientId = id;
        this.serverDirPath = directoryPath;
    }

    @Override
    public void run() {
        try (Socket socket = this.connectionSocket) {
            InputStream inFromClient = socket.getInputStream();
            OutputStream output = socket.getOutputStream();
            BufferedReader reader = new BufferedReader(new InputStreamReader(inFromClient));
            PrintWriter writer = new PrintWriter(output, true);
            ObjectOutputStream objectOut = new ObjectOutputStream(output);
            objectOut.flush();

            objectOut.writeObject("Servidor conectado! ID do cliente: " + clientId);
            objectOut.flush();

            File directoryFile = serverDirPath.toFile();
            String[] listedFiles = directoryFile.list();
            List<String> fileNames = new ArrayList<>();
            if (listedFiles != null) {
                for (String name : listedFiles) {
                    File candidate = new File(directoryFile, name);
                    if (candidate.isFile()) {
                        fileNames.add(name);
                    }
                }
            }

            objectOut.writeObject(String.valueOf(fileNames.size()));
            objectOut.flush();
            for (String fileName : fileNames) {
                objectOut.writeObject(fileName);
                objectOut.flush();
            }

            String commandOrFileName = reader.readLine();
            if (commandOrFileName == null || commandOrFileName.isBlank()) {
                return;
            }

            if (commandOrFileName.startsWith("DOWNLOAD:")) {
                String requestedFileName = commandOrFileName.substring("DOWNLOAD:".length()).trim();
                handleDownload(requestedFileName, objectOut, output);
            } else if (commandOrFileName.startsWith("UPLOAD:")) {
                String uploadFileName = commandOrFileName.substring("UPLOAD:".length()).trim();
                handleUpload(uploadFileName, inFromClient, writer);
            }
        } catch (Exception ex) {
            System.out.println("Erro ao atender cliente ID " + clientId + ": " + ex.getMessage());
        }
    }

    private void handleDownload(String fileName, ObjectOutputStream objectOut, OutputStream output) {
        Path targetFile = serverDirPath.resolve(fileName).normalize();
        if (!targetFile.startsWith(serverDirPath.normalize()) || !Files.exists(targetFile) || Files.isDirectory(targetFile)) {
            try {
                objectOut.writeObject("FileNotFound");
                objectOut.flush();
            } catch (Exception ignored) {
            }
            System.out.println("Arquivo nao encontrado para download: " + fileName);
            return;
        }

        try {
            long fileSize = Files.size(targetFile);
            objectOut.writeObject("Success");
            objectOut.writeLong(fileSize);
            objectOut.flush();

            try (BufferedInputStream fileIn = new BufferedInputStream(new FileInputStream(targetFile.toFile()))) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int bytesRead;
                while ((bytesRead = fileIn.read(buffer)) != -1) {
                    output.write(buffer, 0, bytesRead);
                }
                output.flush();
            }
            System.out.println("Download concluido para cliente ID " + clientId + ": " + fileName);
        } catch (Exception ex) {
            System.out.println("Erro durante o download de " + fileName + ": " + ex.getMessage());
        }
    }

    private void handleUpload(String fileName, InputStream inFromClient, PrintWriter writer) {
        if (fileName.isBlank() || fileName.contains("/") || fileName.contains("\\")) {
            writer.println("ERROR:Nome de arquivo invalido.");
            return;
        }

        Path destinationFile = serverDirPath.resolve(fileName).normalize();
        if (!destinationFile.startsWith(serverDirPath.normalize())) {
            writer.println("ERROR:Caminho invalido.");
            return;
        }

        try {
            String sizeLine = new BufferedReader(new InputStreamReader(inFromClient)).readLine();
            long fileSize = Long.parseLong(sizeLine.trim());

            try (FileOutputStream fileOut = new FileOutputStream(destinationFile.toFile());
                 DataOutputStream dataOut = new DataOutputStream(fileOut)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                long remaining = fileSize;
                while (remaining > 0) {
                    int toRead = (int) Math.min(buffer.length, remaining);
                    int bytesRead = inFromClient.read(buffer, 0, toRead);
                    if (bytesRead == -1) {
                        break;
                    }
                    dataOut.write(buffer, 0, bytesRead);
                    remaining -= bytesRead;
                }
                dataOut.flush();
            }

            writer.println("OK");
            System.out.println("Upload concluido do cliente ID " + clientId + ": " + fileName);
        } catch (Exception ex) {
            writer.println("ERROR:" + ex.getMessage());
            System.out.println("Erro durante o upload de " + fileName + ": " + ex.getMessage());
        }
    }
}