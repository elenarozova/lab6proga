package client.managers;

import client.Client;
import data.ChunkedReceiver;
import data.ChunkedSender;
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

            connect();
            ByteArrayOutputStream baos = new ByteArrayOutputStream();

            ObjectOutputStream oos = new ObjectOutputStream(baos);
            oos.writeObject(command);

            oos.flush();
            byte[] commandData = baos.toByteArray();
            System.out.println("Длина команды до отправки: " + commandData.length);
            ChunkedSender.sendChunkedNonBlocking(channel,commandData);

            byte[] responseBytes = ChunkedReceiver.receiveChunkedNonBlocking(channel);

            ByteArrayInputStream bais = new ByteArrayInputStream(responseBytes);
            ObjectInputStream ois = new ObjectInputStream(bais);
            ResponsePacket response = (ResponsePacket) ois.readObject();

            close();

            return response;
        } catch (IOException e) {
            Client.inout.write("Не удалось закрыть соединение");
            return new ResponsePacket(null, null);
        } catch (ClassNotFoundException e) {
            Client.inout.write("Ошибка десериализации");
            return new ResponsePacket(null, "Ошибка формата ответа");
        }
    }



    public void close() throws IOException {
        channel.close();
    }

}
