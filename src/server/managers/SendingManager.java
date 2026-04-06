package server.managers;

import data.ChunkedSender;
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

            ChunkedSender.sendChunked(socket.getOutputStream(), responseBytes);

            Server.logger.info("Ответ отправлен, длина: " + responseBytes.length);

        } catch (IOException exception) {
            Server.logger.warn("Client is disconnected!");
        }
    }
}
