package server.managers;

import data.ChunkedReceiver;
import data.CommandPacket;
import data.ResponsePacket;
import server.Server;

import java.io.*;
import java.net.Socket;

public class ResponseManager {

    public ResponsePacket get(Socket socket) {
        try {
            byte[] commandBytes = ChunkedReceiver.receiveChunked(socket.getInputStream());
            ByteArrayInputStream bais = new ByteArrayInputStream(commandBytes);

            ObjectInputStream ois = new ObjectInputStream(bais);

            CommandPacket command = (CommandPacket) ois.readObject();

            System.out.println("Длина команды после получения: " + commandBytes.length);
            Server.logger.info("Получена команда: " + command.getType());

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

}