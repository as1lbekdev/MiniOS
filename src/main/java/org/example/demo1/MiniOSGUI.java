package org.example.demo1;

import javafx.animation.*;
import javafx.application.Application;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.*;
import java.io.*;
import java.nio.file.*;

public class MiniOSGUI extends Application {
    private static final int MAX_MEMORY = 1024 * 1024; // KB da (1024 MB)
    private List<Process> processes = new ArrayList<>();
    private List<FileEntry> files = new ArrayList<>();
    private int usedMemory = 0; // KB da
    private Random random = new Random();

    private TextArea terminal;
    private TextField commandInput;
    private ProgressBar memoryBar;
    private Label memoryLabel;
    private ListView<String> processListView;
    private ListView<String> fileListView;
    private VBox mainContainer;
    private boolean bootComplete = false;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("MiniOS v1.0");

        mainContainer = new VBox();
        Scene scene = new Scene(mainContainer, 1200, 700);
        scene.getStylesheets().add(getStylesheet());

        showBootSequence(primaryStage, scene);

        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private void showBootSequence(Stage stage, Scene scene) {
        VBox bootScreen = new VBox(20);
        bootScreen.setAlignment(Pos.CENTER);
        bootScreen.setStyle("-fx-background-color: #0a0a0a;");

        Label titleLabel = new Label("MiniOS v1.0");
        titleLabel.setStyle("-fx-font-size: 48px; -fx-font-weight: bold; -fx-text-fill: #00ff41;");

        Label bootLabel = new Label("Tizim yuklanmoqda...");
        bootLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: #00ff41;");

        ProgressBar bootProgress = new ProgressBar(0);
        bootProgress.setPrefWidth(400);
        bootProgress.setStyle("-fx-accent: #00ff41;");

        TextArea bootLog = new TextArea();
        bootLog.setEditable(false);
        bootLog.setPrefSize(600, 300);
        bootLog.setStyle("-fx-control-inner-background: #0a0a0a; -fx-text-fill: #00ff41; " +
                "-fx-font-family: 'Consolas', 'Monaco', monospace; -fx-font-size: 14px;");

        bootScreen.getChildren().addAll(titleLabel, bootLabel, bootProgress, bootLog);
        mainContainer.getChildren().add(bootScreen);

        String[] bootMessages = {
                "BIOS yuklanmoqda...",
                "Bootloader topildi...",
                "Kernel yuklanmoqda...",
                "Xotira tekshirilmoqda: 1024 MB OK",
                "CPU aniqlandi: MiniCPU 1.0",
                "Fayl tizimi yuklanmoqda...",
                "Shell ishga tushirilmoqda...",
                "Tizim tayyor!"
        };

        Timeline bootTimeline = new Timeline();
        for (int i = 0; i < bootMessages.length; i++) {
            final int index = i;
            KeyFrame keyFrame = new KeyFrame(
                    Duration.seconds(i * 0.5),
                    e -> {
                        bootLog.appendText(bootMessages[index] + "\n");
                        bootProgress.setProgress((index + 1) / (double) bootMessages.length);

                        if (index == bootMessages.length - 1) {
                            PauseTransition pause = new PauseTransition(Duration.seconds(1));
                            pause.setOnFinished(evt -> {
                                mainContainer.getChildren().clear();
                                initMainUI(stage);
                                bootComplete = true;
                            });
                            pause.play();
                        }
                    }
            );
            bootTimeline.getKeyFrames().add(keyFrame);
        }
        bootTimeline.play();
    }

    private void initMainUI(Stage stage) {
        HBox header = createHeader();
        HBox content = new HBox(10);
        content.setPadding(new Insets(10));
        content.setStyle("-fx-background-color: #1a1a1a;");

        VBox sidebar = createSidebar();
        VBox terminalContainer = createTerminal();
        VBox systemInfo = createSystemInfo();

        HBox.setHgrow(terminalContainer, Priority.ALWAYS);
        content.getChildren().addAll(sidebar, terminalContainer, systemInfo);

        mainContainer.getChildren().addAll(header, content);

        printToTerminal("MiniOS v1.0 ga xush kelibsiz!");
        printToTerminal("Yordam uchun 'help' buyrug'ini kiriting\n");
    }

    private HBox createHeader() {
        HBox header = new HBox();
        header.setPadding(new Insets(15, 20, 15, 20));
        header.setAlignment(Pos.CENTER_LEFT);
        header.setStyle("-fx-background-color: linear-gradient(to right, #00ff41, #00cc33); " +
                "-fx-effect: dropshadow(gaussian, rgba(0,255,65,0.4), 10, 0, 0, 2);");

        Label title = new Label("⚡ MiniOS");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #0a0a0a;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label clock = new Label();
        clock.setStyle("-fx-font-size: 14px; -fx-text-fill: #0a0a0a; -fx-font-weight: bold;");

        Timeline clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            clock.setText(new java.text.SimpleDateFormat("HH:mm:ss").format(new Date()));
        }));
        clockTimeline.setCycleCount(Timeline.INDEFINITE);
        clockTimeline.play();

        header.getChildren().addAll(title, spacer, clock);
        return header;
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(10);
        sidebar.setPrefWidth(200);
        sidebar.setPadding(new Insets(10));
        sidebar.setStyle("-fx-background-color: #151515; -fx-background-radius: 5;");

        Label menuLabel = new Label("📋 MENYU");
        menuLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #00ff41;");

        Button helpBtn = createMenuButton("❓ Yordam", "help");
        Button lsBtn = createMenuButton("📁 Fayllar", "ls");
        Button psBtn = createMenuButton("⚙️ Jarayonlar", "ps");
        Button memBtn = createMenuButton("💾 Xotira", "mem");
        Button clearBtn = createMenuButton("🗑️ Tozalash", "clear");
        Button shutdownBtn = createMenuButton("🔴 O'chirish", "shutdown");

        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: #333;");

        sidebar.getChildren().addAll(menuLabel, sep, helpBtn, lsBtn, psBtn, memBtn, clearBtn,
                new Region(), shutdownBtn);
        VBox.setVgrow(sidebar.getChildren().get(sidebar.getChildren().size() - 2), Priority.ALWAYS);

        return sidebar;
    }

    private Button createMenuButton(String text, String command) {
        Button btn = new Button(text);
        btn.setPrefWidth(180);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setStyle("-fx-background-color: #2a2a2a; -fx-text-fill: #ffffff; " +
                "-fx-font-size: 13px; -fx-padding: 10; -fx-background-radius: 5; " +
                "-fx-border-color: transparent; -fx-border-width: 2; -fx-border-radius: 5;");

        btn.setOnMouseEntered(e -> btn.setStyle(
                "-fx-background-color: #3a3a3a; -fx-text-fill: #00ff41; " +
                        "-fx-font-size: 13px; -fx-padding: 10; -fx-background-radius: 5; " +
                        "-fx-border-color: #00ff41; -fx-border-width: 2; -fx-border-radius: 5;"));

        btn.setOnMouseExited(e -> btn.setStyle(
                "-fx-background-color: #2a2a2a; -fx-text-fill: #ffffff; " +
                        "-fx-font-size: 13px; -fx-padding: 10; -fx-background-radius: 5; " +
                        "-fx-border-color: transparent; -fx-border-width: 2; -fx-border-radius: 5;"));

        btn.setOnAction(e -> executeCommand(command));
        return btn;
    }

    private VBox createTerminal() {
        VBox container = new VBox(10);
        container.setPadding(new Insets(10));
        container.setStyle("-fx-background-color: #0f0f0f; -fx-background-radius: 5; " +
                "-fx-border-color: #00ff41; -fx-border-width: 2; -fx-border-radius: 5;");

        Label terminalLabel = new Label("💻 TERMINAL");
        terminalLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #00ff41;");

        terminal = new TextArea();
        terminal.setEditable(false);
        terminal.setWrapText(true);
        terminal.setStyle("-fx-control-inner-background: #000000; -fx-text-fill: #00ff41; " +
                "-fx-font-family: 'Consolas', 'Monaco', monospace; -fx-font-size: 14px; " +
                "-fx-highlight-fill: #00ff41; -fx-highlight-text-fill: #000000;");
        VBox.setVgrow(terminal, Priority.ALWAYS);

        HBox inputBox = new HBox(5);
        Label prompt = new Label("miniOS>");
        prompt.setStyle("-fx-text-fill: #00ff41; -fx-font-family: 'Consolas', monospace; " +
                "-fx-font-size: 14px; -fx-font-weight: bold;");

        commandInput = new TextField();
        commandInput.setStyle("-fx-background-color: #1a1a1a; -fx-text-fill: #00ff41; " +
                "-fx-font-family: 'Consolas', monospace; -fx-font-size: 14px; " +
                "-fx-prompt-text-fill: #555555;");
        commandInput.setPromptText("buyruq kiriting...");
        HBox.setHgrow(commandInput, Priority.ALWAYS);

        commandInput.setOnAction(e -> {
            String cmd = commandInput.getText().trim();
            if (!cmd.isEmpty()) {
                printToTerminal("miniOS> " + cmd);
                executeCommand(cmd);
                commandInput.clear();
            }
        });

        inputBox.getChildren().addAll(prompt, commandInput);
        container.getChildren().addAll(terminalLabel, terminal, inputBox);

        return container;
    }

    private VBox createSystemInfo() {
        VBox infoPanel = new VBox(15);
        infoPanel.setPrefWidth(250);
        infoPanel.setPadding(new Insets(10));
        infoPanel.setStyle("-fx-background-color: #151515; -fx-background-radius: 5;");

        VBox memorySection = new VBox(8);
        Label memLabel = new Label("💾 XOTIRA");
        memLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #00ff41;");

        memoryBar = new ProgressBar(0);
        memoryBar.setPrefWidth(230);
        memoryBar.setStyle("-fx-accent: #00ff41;");

        memoryLabel = new Label("0 / 1024 MB (0%)");
        memoryLabel.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 12px;");

        memorySection.getChildren().addAll(memLabel, memoryBar, memoryLabel);

        VBox processSection = new VBox(8);
        Label procLabel = new Label("⚙️ JARAYONLAR");
        procLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #00ff41;");

        processListView = new ListView<>();
        processListView.setPrefHeight(150);
        processListView.setStyle("-fx-background-color: #0a0a0a; -fx-border-color: #333; " +
                "-fx-border-radius: 3; -fx-text-fill: #ffffff;");

        processSection.getChildren().addAll(procLabel, processListView);

        VBox fileSection = new VBox(8);
        Label fileLabel = new Label("📁 FAYLLAR");
        fileLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #00ff41;");

        fileListView = new ListView<>();
        fileListView.setPrefHeight(150);
        fileListView.setStyle("-fx-background-color: #0a0a0a; -fx-border-color: #333; " +
                "-fx-border-radius: 3; -fx-text-fill: #ffffff;");

        fileSection.getChildren().addAll(fileLabel, fileListView);

        infoPanel.getChildren().addAll(memorySection, processSection, fileSection);
        return infoPanel;
    }

    private void executeCommand(String cmd) {
        if (!bootComplete) return;

        String[] parts = cmd.split(" ", 2);
        String command = parts[0].toLowerCase();
        String arg = parts.length > 1 ? parts[1] : "";

        switch (command) {
            case "help":
                showHelp();
                break;
            case "ls":
                listFiles();
                break;
            case "ps":
                listProcesses();
                break;
            case "run":
                if (!arg.isEmpty()) runProcess(arg);
                else printToTerminal("Xato: dastur nomini ko'rsating");
                break;
            case "kill":
                if (!arg.isEmpty()) {
                    try {
                        killProcess(Integer.parseInt(arg));
                    } catch (NumberFormatException e) {
                        printToTerminal("Xato: noto'g'ri PID");
                    }
                } else printToTerminal("Xato: PID ni ko'rsating");
                break;
            case "mem":
                showMemory();
                break;
            case "mkdir":
                if (!arg.isEmpty()) createDirectory(arg);
                else printToTerminal("Xato: papka nomini ko'rsating");
                break;
            case "touch":
                if (!arg.isEmpty()) createFile(arg);
                else printToTerminal("Xato: fayl nomini ko'rsating");
                break;
            case "echo":
                printToTerminal(arg);
                break;
            case "clear":
                terminal.clear();
                break;
            case "rm":
                if (!arg.isEmpty()) deleteFile(arg);
                else printToTerminal("Xato: fayl nomini ko'rsating");
                break;
            case "write":
                if (!arg.isEmpty()) writeFile(arg);
                else printToTerminal("Xato: fayl nomini ko'rsating");
                break;
            case "read":
            case "cat":
                if (!arg.isEmpty()) readFile(arg);
                else printToTerminal("Xato: fayl nomini ko'rsating");
                break;
            case "shutdown":
            case "exit":
                shutdown();
                break;
            default:
                printToTerminal("Xato: '" + command + "' buyrug'i topilmadi. 'help' ni kiriting");
        }
    }

    private void showHelp() {
        printToTerminal("\n╔═══════════════════════════════════════════════════════╗");
        printToTerminal("║              MAVJUD BUYRUQLAR                         ║");
        printToTerminal("╠═══════════════════════════════════════════════════════╣");
        printToTerminal("║  help           - yordam ko'rsatish                   ║");
        printToTerminal("║  ls             - fayllarni ko'rsatish                ║");
        printToTerminal("║  ps             - jarayonlarni ko'rsatish             ║");
        printToTerminal("║  run [dastur]   - dastur ishga tushirish             ║");
        printToTerminal("║  kill [pid]     - jarayonni to'xtatish               ║");
        printToTerminal("║  mem            - xotira ma'lumotlari                 ║");
        printToTerminal("║  mkdir [nom]    - papka yaratish                      ║");
        printToTerminal("║  touch [nom]    - fayl yaratish (.txt, .pdf, .vhd)   ║");
        printToTerminal("║  write [nom]    - faylga yozish (faqat .txt)          ║");
        printToTerminal("║  read/cat [nom] - faylni o'qish                       ║");
        printToTerminal("║  rm [nom]       - fayl o'chirish                      ║");
        printToTerminal("║  echo [matn]    - matnni chiqarish                    ║");
        printToTerminal("║  clear          - ekranni tozalash                    ║");
        printToTerminal("║  exit/shutdown  - tizimni o'chirish                   ║");
        printToTerminal("╚═══════════════════════════════════════════════════════╝\n");
    }

    private void listFiles() {
        File currentDir = new File(".");
        for (File diskFile : currentDir.listFiles()) {
            boolean exists = false;
            for (FileEntry vf : files) {
                if (vf.name.equals(diskFile.getName())) {
                    exists = true;
                    break;
                }
            }

            if (!exists && !diskFile.getName().startsWith(".")) {
                String type = diskFile.isDirectory() ? "dir" : getFileType(diskFile.getName());
                int size = (int) (diskFile.length() / 1024); // KB ga o'tkazish
                if (size == 0 && diskFile.length() > 0) size = 1; // Minimal 1 KB
                String content = "";

                if (!type.equals("dir") && type.equals("txt")) {
                    try (Scanner sc = new Scanner(diskFile)) {
                        StringBuilder sb = new StringBuilder();
                        while (sc.hasNextLine()) {
                            sb.append(sc.nextLine()).append("\n");
                        }
                        content = sb.toString();
                    } catch (Exception e) {
                        content = "";
                    }
                }

                files.add(new FileEntry(diskFile.getName(), type, size, content));
            }
        }

        fileListView.getItems().clear();
        printToTerminal("\n📁 FAYLLAR RO'YXATI:");
        printToTerminal("─────────────────────────────────────");

        if (files.isEmpty()) {
            printToTerminal("  (Bo'sh)");
            fileListView.getItems().add("(Bo'sh)");
        } else {
            for (FileEntry file : files) {
                String icon = getFileIcon(file.type);
                String info = file.type.equals("dir") ?
                        icon + " " + file.name + " [DIR]" :
                        icon + " " + file.name + " (" + file.size + " KB) [" + file.type.toUpperCase() + "]";
                printToTerminal("  " + info);
                fileListView.getItems().add(info);
            }
        }
        printToTerminal("");
    }

    private String getFileType(String filename) {
        if (filename.lastIndexOf('.') > 0) {
            return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
        }
        return "txt";
    }

    private String getFileIcon(String type) {
        switch (type) {
            case "dir":
                return "📂";
            case "pdf":
                return "📕";
            case "jpg":
            case "jpeg":
            case "png":
            case "gif":
            case "img":
                return "🖼️";
            case "vhd":
                return "💿";
            case "txt":
                return "📄";
            case "exe":
                return "⚙️";
            case "zip":
            case "rar":
                return "📦";
            default:
                return "📄";
        }
    }

    private void listProcesses() {
        processListView.getItems().clear();
        printToTerminal("\n⚙️ FAOL JARAYONLAR:");
        printToTerminal("─────────────────────────────────────");
        printToTerminal(String.format("%-8s %-20s %-10s", "PID", "NOM", "XOTIRA"));
        printToTerminal("─────────────────────────────────────");

        List<Process> activeProcs = new ArrayList<>();
        for (Process p : processes) {
            if (p.active) activeProcs.add(p);
        }

        if (activeProcs.isEmpty()) {
            printToTerminal("  Hech qanday jarayon ishlamayapti");
            processListView.getItems().add("(Bo'sh)");
        } else {
            for (Process p : activeProcs) {
                String info = String.format("%-8d %-20s %d KB", p.pid, p.name, p.memory);
                printToTerminal("  " + info);
                processListView.getItems().add(p.name + " (PID:" + p.pid + ")");
            }
        }
        printToTerminal("");
    }

    private void runProcess(String name) {
        int pid = 1000 + random.nextInt(9000);
        int memory = 50 + random.nextInt(100); // KB da

        if (usedMemory + memory > MAX_MEMORY) {
            printToTerminal("❌ Xato: yetarli xotira yo'q");
            return;
        }

        Process process = new Process(pid, name, memory);
        processes.add(process);
        usedMemory += memory;

        updateMemoryDisplay();
        printToTerminal("✅ Jarayon ishga tushirildi: " + name + " (PID: " + pid + ")");

        processListView.getItems().add(name + " (PID:" + pid + ")");
    }

    private void killProcess(int pid) {
        for (Process p : processes) {
            if (p.active && p.pid == pid) {
                usedMemory -= p.memory;
                p.active = false;
                updateMemoryDisplay();
                printToTerminal("✅ Jarayon to'xtatildi: " + pid);
                processListView.getItems().removeIf(s -> s.contains("PID:" + pid));
                return;
            }
        }
        printToTerminal("❌ Xato: " + pid + " PID topilmadi");
    }

    private void showMemory() {
        int freeMemory = MAX_MEMORY - usedMemory;
        float percentage = (float) usedMemory / MAX_MEMORY * 100;

        printToTerminal("\n💾 XOTIRA HOLATI:");
        printToTerminal("─────────────────────────────────────");
        printToTerminal("  Jami:        " + (MAX_MEMORY / 1024) + " MB");
        printToTerminal("  Ishlatilgan: " + String.format("%.2f", usedMemory / 1024.0) + " MB");
        printToTerminal("  Bo'sh:       " + String.format("%.2f", freeMemory / 1024.0) + " MB");
        printToTerminal(String.format("  Foiz:        %.1f%%", percentage));
        printToTerminal("");
    }

    private void createDirectory(String name) {
        for (FileEntry f : files) {
            if (f.name.equals(name)) {
                printToTerminal("❌ Xato: '" + name + "' allaqachon mavjud");
                return;
            }
        }

        int dirSize = 4; // Papka uchun minimal 4 KB

        if (usedMemory + dirSize > MAX_MEMORY) {
            printToTerminal("❌ Xato: yetarli xotira yo'q");
            return;
        }

        try {
            File diskFile = new File(name);
            if (diskFile.mkdir()) {
                files.add(new FileEntry(name, "dir", dirSize, ""));
                usedMemory += dirSize;
                updateMemoryDisplay();

                printToTerminal("✅ Papka yaratildi: " + name);
                printToTerminal("   Manzil: " + diskFile.getAbsolutePath());
                printToTerminal("   Ajratilgan xotira: " + dirSize + " KB");
                fileListView.getItems().add("📂 " + name);
            } else {
                printToTerminal("❌ Xato: papka allaqachon mavjud");
            }
        } catch (Exception e) {
            printToTerminal("❌ Xato: papka yaratib bo'lmadi - " + e.getMessage());
        }
    }

    private void createFile(String name) {
        for (FileEntry f : files) {
            if (f.name.equals(name)) {
                printToTerminal("❌ Xato: '" + name + "' allaqachon mavjud");
                return;
            }
        }

        String fileType = getFileType(name);
        int fileSize = getInitialFileSize(fileType);

        if (usedMemory + fileSize > MAX_MEMORY) {
            printToTerminal("❌ Xato: yetarli xotira yo'q");
            return;
        }

        try {
            File diskFile = new File(name);
            if (diskFile.createNewFile()) {
                files.add(new FileEntry(name, fileType, fileSize, ""));
                usedMemory += fileSize;
                updateMemoryDisplay();

                String icon = getFileIcon(fileType);
                printToTerminal("✅ Fayl yaratildi: " + name);
                printToTerminal("   Turi: " + fileType.toUpperCase());
                printToTerminal("   Manzil: " + diskFile.getAbsolutePath());
                printToTerminal("   Ajratilgan xotira: " + fileSize + " KB");
                fileListView.getItems().add(icon + " " + name);
            } else {
                printToTerminal("❌ Xato: fayl allaqachon mavjud");
            }
        } catch (Exception e) {
            printToTerminal("❌ Xato: fayl yaratib bo'lmadi - " + e.getMessage());
        }
    }

    private int getInitialFileSize(String fileType) {
        switch (fileType) {
            case "txt":
                return 1; // 1 KB
            case "pdf":
                return 100; // 100 KB
            case "jpg":
            case "jpeg":
            case "png":
            case "gif":
            case "img":
                return 200; // 200 KB
            case "vhd":
                return 500; // 500 KB
            case "exe":
                return 150; // 150 KB
            case "zip":
            case "rar":
                return 300; // 300 KB
            default:
                return 1; // 1 KB
        }
    }

    private void deleteFile(String name) {
        FileEntry toRemove = null;
        for (FileEntry f : files) {
            if (f.name.equals(name)) {
                toRemove = f;
                break;
            }
        }

        File diskFile = new File(name);

        if (toRemove != null) {
            usedMemory -= toRemove.size;
            updateMemoryDisplay();
            files.remove(toRemove);

            if (diskFile.exists()) {
                if (toRemove.type.equals("dir")) {
                    deleteDirectory(diskFile);
                } else {
                    diskFile.delete();
                }
                printToTerminal("✅ O'chirildi: " + name);
                printToTerminal("   Bo'shatilgan xotira: " + toRemove.size + " KB");
            } else {
                printToTerminal("✅ Virtual tizimdan o'chirildi: " + name);
            }

            fileListView.getItems().removeIf(s -> s.contains(name));
        } else if (diskFile.exists()) {
            if (diskFile.isDirectory()) {
                deleteDirectory(diskFile);
            } else {
                diskFile.delete();
            }
            printToTerminal("✅ Diskdan o'chirildi: " + name);
        } else {
            printToTerminal("❌ Xato: '" + name + "' topilmadi");
        }
    }

    private void deleteDirectory(File dir) {
        File[] contents = dir.listFiles();
        if (contents != null) {
            for (File f : contents) {
                if (f.isDirectory()) {
                    deleteDirectory(f);
                } else {
                    f.delete();
                }
            }
        }
        dir.delete();
    }

    private void writeFile(String name) {
        FileEntry targetFile = null;
        for (FileEntry f : files) {
            if (f.name.equals(name) && !f.type.equals("dir")) {
                targetFile = f;
                break;
            }
        }

        File diskFile = new File(name);

        if (targetFile == null) {
            if (diskFile.exists() && !diskFile.isDirectory()) {
                String fileType = getFileType(name);
                try (Scanner sc = new Scanner(diskFile)) {
                    StringBuilder existingContent = new StringBuilder();
                    while (sc.hasNextLine()) {
                        existingContent.append(sc.nextLine()).append("\n");
                    }
                    int sizeKB = (int) Math.ceil(existingContent.length() / 1024.0);
                    if (sizeKB == 0) sizeKB = 1;
                    targetFile = new FileEntry(name, fileType, sizeKB, existingContent.toString());
                    files.add(targetFile);
                } catch (Exception e) {
                    printToTerminal("❌ Xato: faylni o'qib bo'lmadi");
                    return;
                }
            } else {
                printToTerminal("❌ Xato: '" + name + "' topilmadi. Avval 'touch " + name + "' orqali yarating");
                return;
            }
        }

        if (!targetFile.type.equals("txt")) {
            printToTerminal("❌ Xato: faqat .txt faylga yozish mumkin");
            return;
        }

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Faylga yozish");
        dialog.setHeaderText("Fayl: " + name);
        dialog.setContentText("Matnni kiriting:");

        TextArea textArea = new TextArea();
        textArea.setPrefRowCount(10);
        textArea.setPrefColumnCount(50);
        textArea.setWrapText(true);
        textArea.setPromptText("Bu yerga yozing...");
        textArea.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 13px;");

        if (!targetFile.content.isEmpty()) {
            textArea.setText(targetFile.content);
        }

        dialog.getDialogPane().setContent(textArea);
        Optional<String> result = dialog.showAndWait();

        if (result.isPresent()) {
            String newContent = textArea.getText();

            int oldSize = targetFile.size;
            int newSize = (int) Math.ceil(newContent.length() / 1024.0); // Baytdan KB ga
            if (newSize == 0 && newContent.length() > 0) newSize = 1; // Minimal 1 KB
            int sizeDiff = newSize - oldSize;

            if (usedMemory + sizeDiff > MAX_MEMORY && sizeDiff > 0) {
                printToTerminal("❌ Xato: yetarli xotira yo'q");
                return;
            }

            targetFile.content = newContent;
            targetFile.size = newSize;
            usedMemory += sizeDiff;
            updateMemoryDisplay();

            try (FileWriter writer = new FileWriter(diskFile, false)) {
                writer.write(newContent);
                printToTerminal("✅ Fayl saqlandi: " + name + " (" + targetFile.size + " KB)");
                printToTerminal("   Manzil: " + diskFile.getAbsolutePath());
            } catch (Exception e) {
                printToTerminal("❌ Xato: faylni diskga yozib bo'lmadi - " + e.getMessage());
            }
        } else {
            printToTerminal("⚠️ Fayl yozish bekor qilindi");
        }
    }

    private void readFile(String name) {
        FileEntry targetFile = null;

        for (FileEntry f : files) {
            if (f.name.equals(name) && !f.type.equals("dir")) {
                targetFile = f;
                break;
            }
        }

        File diskFile = new File(name);

        if (targetFile == null && diskFile.exists() && !diskFile.isDirectory()) {
            try (Scanner sc = new Scanner(diskFile)) {
                StringBuilder content = new StringBuilder();
                while (sc.hasNextLine()) {
                    content.append(sc.nextLine()).append("\n");
                }
                String fileType = getFileType(name);
                int sizeKB = (int) Math.ceil(content.length() / 1024.0);
                if (sizeKB == 0) sizeKB = 1;
                targetFile = new FileEntry(name, fileType, sizeKB, content.toString());
                files.add(targetFile);
            } catch (Exception e) {
                printToTerminal("❌ Xato: faylni o'qib bo'lmadi - " + e.getMessage());
                return;
            }
        } else if (targetFile == null) {
            printToTerminal("❌ Xato: '" + name + "' fayl topilmadi");
            return;
        }

        if (!targetFile.type.equals("txt")) {
            printToTerminal("❌ Xato: faqat .txt faylni o'qish mumkin");
            printToTerminal("   Fayl turi: " + targetFile.type.toUpperCase());
            printToTerminal("   Hajmi: " + targetFile.size + " KB");
            return;
        }

        printToTerminal("\n╔═══ " + name + " ═══");
        if (targetFile.content.isEmpty()) {
            printToTerminal("║ (Fayl bo'sh)");
        } else {
            String[] lines = targetFile.content.split("\n");
            for (String line : lines) {
                printToTerminal("║ " + line);
            }
        }
        printToTerminal("╚" + "═".repeat(name.length() + 8) + "\n");
    }

    private void shutdown() {
        printToTerminal("\n🔴 Tizim o'chirilmoqda...");
        PauseTransition pause = new PauseTransition(Duration.seconds(1));
        pause.setOnFinished(e -> System.exit(0));
        pause.play();
    }

    private void updateMemoryDisplay() {
        double percentage = (double) usedMemory / MAX_MEMORY;
        memoryBar.setProgress(percentage);
        memoryLabel.setText(String.format("%.2f", usedMemory / 1024.0) + " / " + (MAX_MEMORY / 1024) +
                " MB (" + String.format("%.1f%%", percentage * 100) + ")");
    }

    private void printToTerminal(String text) {
        terminal.appendText(text + "\n");
        terminal.setScrollTop(Double.MAX_VALUE);
    }

    private String getStylesheet() {
        return "data:text/css;base64," + Base64.getEncoder().encodeToString(
                (".text-area { -fx-background-color: #000000; }" +
                        ".text-area .content { -fx-background-color: #000000; }" +
                        ".list-view { -fx-background-color: #0a0a0a; }" +
                        ".list-cell { -fx-background-color: #0a0a0a; -fx-text-fill: #ffffff; }" +
                        ".list-cell:selected { -fx-background-color: #00ff41; -fx-text-fill: #000000; }").getBytes()
        );
    }

    static class Process {
        int pid;
        String name;
        int memory; // KB da
        boolean active = true;

        Process(int pid, String name, int memory) {
            this.pid = pid;
            this.name = name;
            this.memory = memory;
        }
    }

    static class FileEntry {
        String name;
        String type;
        int size; // KB da
        String content;

        FileEntry(String name, String type, int size, String content) {
            this.name = name;
            this.type = type;
            this.size = size;
            this.content = content != null ? content : "";
        }

        FileEntry(String name, String type, int size) {
            this(name, type, size, "");
        }
    }
}