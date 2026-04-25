package server.managers;

public class FileManAdapter {
    FileSaveLoad adapt;
    public FileManAdapter(FileSaveLoad adapt){
        this.adapt=adapt;
    }

    public void loadData(String filename) {
        adapt.load(filename);
    }

    public void saveData(String filename) {
        adapt.save(filename);
    }
}
