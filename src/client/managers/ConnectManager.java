package client.managers;

import client.Client;
import data.CommandPacket;
import data.ResponsePacket;
import server.Server;

import java.io.*;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;

public class ConnectManager {

    private SocketChannel channel;
    private String host;
    private int port;

    public ConnectManager(String address, int port){
        this.host = address;
        this.port = port;
    }

    public void connect(){
        try {
            channel = SocketChannel.open();
            channel.configureBlocking(false);
            channel.connect(new InetSocketAddress(host,port));
            while (!channel.finishConnect()) {
                try {
                    Thread.sleep(10);
                } catch (InterruptedException e) {
                    Client.inout.write("Не удалось соединиться с сервером");
                }
            }

        } catch (IOException | IllegalArgumentException e) {
            Client.inout.write("Сервер не подключен");
        }
    }

    public ResponsePacket sendCommand(CommandPacket command) {
        try {
            // 1. Подключаемся
            connect();

            // 2. Сериализуем команду в байты с префиксом длины
            byte[] commandData = serializeWithLength(command);

            // 3. Отправляем данные
            sendData(commandData);

            // 4. Получаем ответ (с префиксом длины от сервера)
            ResponsePacket response = receiveResponse();

            // 5. Закрываем соединение
            close();

            return response;
        } catch (IOException e) {
            Client.inout.write("Не удалось закрыть соединение");
            return new ResponsePacket(null, null);
        }
    }

    private byte[] serializeWithLength(CommandPacket command) throws IOException {
        // Сначала сериализуем сам объект в байты
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(baos);
        oos.writeObject(command);
        oos.flush();
        byte[] objectBytes = baos.toByteArray();

        // Теперь создаем массив: [длина (4 байта)] + [данные объекта]
        ByteBuffer buffer = ByteBuffer.allocate(4 + objectBytes.length);
        buffer.putInt(objectBytes.length);  // первые 4 байта - длина
        buffer.put(objectBytes);             // остальные - данные
        return buffer.array();
    }


    private void sendData(byte[] data) throws IOException {
        ByteBuffer buffer = ByteBuffer.wrap(data);

        // В неблокирующем режиме write может отправить не все данные
        // Поэтому крутим цикл, пока не отправим всё
        while (buffer.hasRemaining()) {
            int bytesWritten = channel.write(buffer);
            if (bytesWritten == 0) {
                // Канал временно не готов к записи, даем ему время
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Сообщение не было отпрвлено");
                }
            }
        }
    }

    private ResponsePacket receiveResponse() throws IOException {
        // 1. Сначала читаем 4 байта - длину ответа
        ByteBuffer lengthBuffer = ByteBuffer.allocate(4);
        readFully(lengthBuffer);  // читаем ровно 4 байта

        lengthBuffer.flip();
        int responseLength = lengthBuffer.getInt();  // получаем длину

        // 2. Теперь читаем ровно столько байт, сколько указано в длине
        ByteBuffer dataBuffer = ByteBuffer.allocate(responseLength);
        readFully(dataBuffer);

        // 3. Десериализуем байты обратно в ResponsePacket
        dataBuffer.flip();
        byte[] responseBytes = new byte[responseLength];
        dataBuffer.get(responseBytes);

        try (ByteArrayInputStream bais = new ByteArrayInputStream(responseBytes);
             ObjectInputStream ois = new ObjectInputStream(bais)) {
            return (ResponsePacket) ois.readObject();
        } catch (ClassNotFoundException e) {
            throw new IOException("Failed to deserialize response", e);
        }
    }

    private void readFully(ByteBuffer buffer) throws IOException {
        int bytesToRead = buffer.remaining();
        int bytesRead = 0;

        while (bytesRead < bytesToRead) {
            int read = channel.read(buffer);
            if (read == -1) {
                throw new IOException("Connection closed by server");
            }
            if (read == 0) {
                // Данных пока нет, ждем
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Read interrupted");
                }
            }
            bytesRead += read;
        }
    }

    public void close() throws IOException {
        channel.close();
    }

}
