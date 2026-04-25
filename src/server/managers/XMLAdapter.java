package server.managers;

import server.Server;

public class XMLAdapter implements FileSaveLoad{
    @Override
    public void save(String fileName) {
        Server.fileManager.writeXML(fileName);
    }

    @Override
    public void load(String fileName) {
        Server.fileManager.readXML(fileName);
    }
}
