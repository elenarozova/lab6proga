package server.managers;

import data.CommandPacket;
import data.ResponsePacket;
import server.Server;

import java.io.*;
import java.net.Socket;

public class ResponseManager {

    public ResponsePacket get(Socket socket) {
        try {
            // 1. Получаем входной поток от сокета
            InputStream inputStream = socket.getInputStream();

            // 2. Читаем первые 4 байта - это длина команды
            byte[] lengthBytes = new byte[4];
            readFully(inputStream, lengthBytes, 0, 4);

            // Преобразуем 4 байта в int (длину)
            int commandLength = ((lengthBytes[0] & 0xFF) << 24) |
                    ((lengthBytes[1] & 0xFF) << 16) |
                    ((lengthBytes[2] & 0xFF) << 8)  |
                    (lengthBytes[3] & 0xFF);

            Server.logger.info("Ожидается команда длиной: " + commandLength + " байт");

            // 3. Читаем ровно commandLength байт (сериализованную команду)
            byte[] commandBytes = new byte[commandLength];
            readFully(inputStream, commandBytes, 0, commandLength);

            // 4. Восстанавливаем CommandPacket из байтов
            ByteArrayInputStream bais = new ByteArrayInputStream(commandBytes);
            ObjectInputStream ois = new ObjectInputStream(bais);
            CommandPacket command = (CommandPacket) ois.readObject();
            ois.close();

            Server.logger.info("Получена команда: " + command.getType());

            // 5. Обрабатываем команду (эта часть осталась без изменений)
            ResponsePacket response = Server.manPars.parseCommand(command, socket);
            Server.logger.info("Сформирован ответ: " + response.getMessage());

            return response;

        } catch (InvalidClassException | NotSerializableException exception) {
            Server.logger.error("Ошибка сериализации");
        } catch (ClassNotFoundException exception) {
            Server.logger.error("Класс команды не найден");
        } catch (IOException exception) {
            Server.logger.error("Ошибка ввода-вывода при чтении команды");
        }
        return new ResponsePacket(null, "Ошибка на сервере при чтении команды");
    }

    // Вспомогательный метод: читает ровно нужное количество байт
    private void readFully(InputStream inputStream, byte[] buffer, int offset, int length) throws IOException {
        int bytesRead = 0;
        while (bytesRead < length) {
            int read = inputStream.read(buffer, offset + bytesRead, length - bytesRead);
            if (read == -1) {
                throw new IOException("Соединение разорвано при чтении данных");
            }
            bytesRead += read;
        }
    }
}