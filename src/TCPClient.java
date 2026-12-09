import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

public class TCPClient extends JFrame implements ActionListener {
    private static final int DEFAULT_PORT = 3333;
    private static final String DEFAULT_HOST = "localhost";
    private static final int BUFFER_SIZE = 65536;

    private final Path clientDirPath;
    private final String hostAddress;
    private final int portNumber;

    private final JTextField fileNameField;
    private final JButton uploadButton;
    private final JButton downloadButton;
    private final JLabel statusLabel;
    private final JList<String> fileList;
    private final List<String> serverFileNames = new ArrayList<>();

    public TCPClient(String directory, String host, int port) {
        super("TCP CLIENT");
        this.clientDirPath = Paths.get(directory);
        this.hostAddress = host;
        this.portNumber = port;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 850);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel(null);

        Font titleFont = new Font("SansSerif", Font.BOLD, 42);
        JLabel titleLabel = new JLabel("TCP CLIENT");
        titleLabel.setFont(titleFont);
        titleLabel.setBounds(350, 35, 350, 55);
        panel.add(titleLabel);

        Font labelFont = new Font("SansSerif", Font.PLAIN, 18);
        JLabel serverFilesLabel = new JLabel("Arquivos no diretorio do servidor:");
        serverFilesLabel.setFont(labelFont);
        serverFilesLabel.setBounds(300, 110, 420, 35);
        panel.add(serverFilesLabel);

        fileList = new JList<>();
        fileList.setFont(labelFont);
        JScrollPane scrollPane = new JScrollPane(fileList);
        scrollPane.setBounds(300, 155, 400, 220);
        panel.add(scrollPane);

        fileList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent click) {
                if (click.getClickCount() == 2) {
                    String selected = fileList.getSelectedValue();
                    if (selected != null) {
                        fileNameField.setText(selected);
                    }
                }
            }
        });

        JLabel promptLabel = new JLabel("Nome do arquivo:");
        promptLabel.setFont(labelFont);
        promptLabel.setBounds(120, 420, 220, 45);
        panel.add(promptLabel);

        fileNameField = new JTextField();
        fileNameField.setFont(labelFont);
        fileNameField.setBounds(340, 420, 520, 45);
        panel.add(fileNameField);

        uploadButton = new JButton("Upload");
        uploadButton.setFont(labelFont);
        uploadButton.setBounds(260, 510, 200, 50);
        panel.add(uploadButton);

        downloadButton = new JButton("Download");
        downloadButton.setFont(labelFont);
        downloadButton.setBounds(540, 510, 200, 50);
        panel.add(downloadButton);

        statusLabel = new JLabel("");
        statusLabel.setFont(labelFont);
        statusLabel.setBounds(120, 600, 760, 45);
        panel.add(statusLabel);

        uploadButton.addActionListener(this);
        downloadButton.addActionListener(this);

        getContentPane().add(panel);

        try {
            Files.createDirectories(clientDirPath);
        } catch (Exception ex) {
            statusLabel.setText("Erro ao criar diretorio local: " + ex.getMessage());
        }

        loadServerFileList();
    }

    private void loadServerFileList() {
        try (Socket socket = new Socket(hostAddress, portNumber)) {
            InputStream in = socket.getInputStream();
            ObjectInputStream objectIn = new ObjectInputStream(in);

            String welcomeMessage = (String) objectIn.readObject();
            System.out.println(welcomeMessage);

            int count = Integer.parseInt((String) objectIn.readObject());
            serverFileNames.clear();
            for (int i = 0; i < count; i++) {
                String name = (String) objectIn.readObject();
                serverFileNames.add(name);
            }

            refreshFileListUi();
            statusLabel.setText("Conectado a " + hostAddress + ":" + portNumber);
        } catch (Exception ex) {
            statusLabel.setText("Falha ao conectar ao servidor: " + ex.getMessage());
        }
    }

    private void refreshFileListUi() {
        String[] sorted = serverFileNames.toArray(new String[0]);
        Arrays.sort(sorted);
        fileList.setListData(sorted);
        fileList.revalidate();
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        String fileName = fileNameField.getText().trim();
        if (fileName.isEmpty()) {
            statusLabel.setText("Digite ou selecione o nome de um arquivo.");
            return;
        }

        if (event.getSource() == uploadButton) {
            performUpload(fileName);
        } else if (event.getSource() == downloadButton) {
            performDownload(fileName);
        }
    }

    private void performUpload(String fileName) {
        Path sourcePath = clientDirPath.resolve(fileName).normalize();
        if (!Files.exists(sourcePath) || Files.isDirectory(sourcePath)) {
            statusLabel.setText("Arquivo nao encontrado em " + clientDirPath + ": " + fileName);
            return;
        }

        try (Socket socket = new Socket(hostAddress, portNumber)) {
            InputStream in = socket.getInputStream();
            OutputStream out = socket.getOutputStream();
            ObjectInputStream objectIn = new ObjectInputStream(in);
            objectIn.readObject(); // consome saudacao
            int count = Integer.parseInt((String) objectIn.readObject());
            for (int i = 0; i < count; i++) {
                objectIn.readObject();
            }

            PrintWriter writer = new PrintWriter(out, true);
            long fileSize = Files.size(sourcePath);

            statusLabel.setText("Enviando " + fileName + "...");
            writer.println("UPLOAD:" + fileName);
            writer.println(fileSize);

            try (BufferedInputStream fileIn = new BufferedInputStream(new FileInputStream(sourcePath.toFile()));
                 DataOutputStream dataOut = new DataOutputStream(out)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int bytesRead;
                while ((bytesRead = fileIn.read(buffer)) != -1) {
                    dataOut.write(buffer, 0, bytesRead);
                }
                dataOut.flush();
            }

            BufferedReader serverResponseReader = new BufferedReader(new InputStreamReader(in));
            String response = serverResponseReader.readLine();
            if ("OK".equals(response)) {
                if (!serverFileNames.contains(fileName)) {
                    serverFileNames.add(fileName);
                }
                refreshFileListUi();
                statusLabel.setText("Upload concluido: " + fileName);
            } else {
                statusLabel.setText("Erro no upload: " + response);
            }
        } catch (Exception ex) {
            statusLabel.setText("Falha no upload: " + ex.getMessage());
        }
    }

    private void performDownload(String fileName) {
        try (Socket socket = new Socket(hostAddress, portNumber)) {
            InputStream in = socket.getInputStream();
            OutputStream out = socket.getOutputStream();
            ObjectInputStream objectIn = new ObjectInputStream(in);
            objectIn.readObject(); // consome saudacao
            int count = Integer.parseInt((String) objectIn.readObject());
            for (int i = 0; i < count; i++) {
                objectIn.readObject();
            }

            PrintWriter writer = new PrintWriter(out, true);
            writer.println("DOWNLOAD:" + fileName);

            String status = (String) objectIn.readObject();
            if (!"Success".equals(status)) {
                statusLabel.setText("Arquivo nao encontrado no servidor: " + fileName);
                return;
            }

            long fileSize = objectIn.readLong();
            File destinationFile = clientDirPath.resolve(fileName).toFile();

            try (FileOutputStream fileOut = new FileOutputStream(destinationFile);
                 DataOutputStream dataOut = new DataOutputStream(fileOut)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                long remaining = fileSize;
                while (remaining > 0) {
                    int toRead = (int) Math.min(buffer.length, remaining);
                    int bytesRead = in.read(buffer, 0, toRead);
                    if (bytesRead == -1) {
                        break;
                    }
                    dataOut.write(buffer, 0, bytesRead);
                    remaining -= bytesRead;
                }
                dataOut.flush();
            }

            statusLabel.setText("Download concluido em " + clientDirPath + ": " + fileName);
        } catch (Exception ex) {
            statusLabel.setText("Falha no download: " + ex.getMessage());
        }
    }

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Informe o diretorio do cliente como primeiro argumento. Ex: java TCPClient client-files");
            return;
        }

        String directory = args[0];
        String host = args.length >= 2 ? args[1] : DEFAULT_HOST;
        int port = DEFAULT_PORT;

        if (args.length >= 3) {
            try {
                port = Integer.parseInt(args[2]);
            } catch (NumberFormatException ex) {
                System.out.println("Porta invalida. Usando a porta padrao " + DEFAULT_PORT + ".");
            }
        }

        final int finalPort = port;
        SwingUtilities.invokeLater(() -> {
            TCPClient client = new TCPClient(directory, host, finalPort);
            client.setVisible(true);
        });
    }
}
