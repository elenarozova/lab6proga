package server.managers;

import data.ResponsePacket;
import server.Server;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.net.Socket;

public class SendingManager {
    public void send(Socket socket, ResponsePacket response) {
        try {
            // 1. Сначала сериализуем ответ в байты
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ObjectOutputStream oos = new ObjectOutputStream(baos);
            oos.writeObject(response);
            oos.flush();
            byte[] responseBytes = baos.toByteArray();

            // 2. Получаем обычный выходной поток от сокета
            OutputStream out = socket.getOutputStream();

            // 3. Отправляем длину (4 байта) - ЭТО НОВОЕ
            out.write((responseBytes.length >> 24) & 0xFF);
            out.write((responseBytes.length >> 16) & 0xFF);
            out.write((responseBytes.length >> 8) & 0xFF);
            out.write(responseBytes.length & 0xFF);

            // 4. Отправляем сами данные (как раньше)
            out.write(responseBytes);
            out.flush();

            Server.logger.info("Ответ отправлен, длина: " + responseBytes.length);

        } catch (IOException exception) {
            Server.logger.warn("Client is disconnected!");
        }
    }
}
