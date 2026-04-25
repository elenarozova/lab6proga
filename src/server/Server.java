package server;

import data.Generate;
import data.LabWork;
import server.comands.Save;
import server.managers.*;
import server.managers.ResponseManager;
import server.modules.ConnectModule;

import java.util.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Server {
    public static FileManager fileManager = new FileManager();
    public static ParserManagerServer manPars = new ParserManagerServer();
    public static Logger logger = LoggerFactory.getLogger(Server.class);
    private static int port = 8888;
    private static ConnectModule conMud;
    public static ResponseManager responseMan = new ResponseManager();
    public static CollectionManager colman = new CollectionManager();
    public static FileManAdapter fileManAdapterXML= new FileManAdapter(new XMLAdapter());
    public static FileManAdapter fileManAdapterCSV = new FileManAdapter(new CSVAdapter());

    private static String filename = "file.xml";
    private static String filenameCSV = "file.csv";

    public static void main(String[] args) {
        if (args.length!=0){
            for (int i = 0; i < args.length; i++) {
                try{
                    int portTest = Integer.parseInt(args[i]);
                    Server.port = portTest;
                }catch (NumberFormatException e){
                    filename = args[i];
                }
            }
        }
        fileManAdapterXML.loadData(filename);
        int idi = Server.colman.getLabWork().values().stream()
                .filter(Objects::nonNull)
                .mapToInt(LabWork::getId)
                .max()
                .orElse(0);
        Generate.setIdi(idi+1);
        conMud = new ConnectModule(port, 10000*60);
        inputOutputServer();;
        conMud.run();
        fileManAdapterXML.saveData(filename);
    }

    public static String getFilename() {
        return filename;
    }

    public static void inputOutputServer() {
        new Thread(() -> {
            Scanner scanner = new Scanner(System.in);
            try {
                while (true) {
                    String input = scanner.nextLine().trim();

                    if (input.equalsIgnoreCase("save")) {
                        Server.logger.info("Экстренное сохранение");
                        try {
                            fileManAdapterXML.saveData(filename);
                        } catch (Exception e) {
                            Server.logger.info("Ошибка при сохранении");
                        }
                    } else if (input.equalsIgnoreCase("saveCSV")) {
                        Server.logger.info("Экстренное сохранение в CSV");
                        try {
                            fileManAdapterCSV.saveData(filenameCSV);
                        } catch (Exception e) {
                            Server.logger.info("Ошибка при сохранении");
                        }
                    }
                    else if (input.equalsIgnoreCase("exit")) {
                        fileManAdapterXML.saveData(filename);
                        Server.logger.info("Отключение сервера");
                        System.exit(0);
                    } else if (input.equalsIgnoreCase("help")) {
                        Server.logger.info("help - справка");
                        Server.logger.info("exit - завершить работу сервера");
                        Server.logger.info("save - сохранить коллекцию");
                        Server.logger.info("saveCSV - сохранить коллекцию в CSV");
                    }
                }
            } catch (NoSuchElementException e) {
                fileManAdapterXML.saveData(filename);
                System.exit(0);
            }
        }).start();
    }

}
