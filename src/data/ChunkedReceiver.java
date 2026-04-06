package data;


import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;


public class ChunkedReceiver {

    private static final int CHUNK_SIZE = 8192;


    public static byte[] receiveChunked(InputStream in) throws IOException {

        int totalLength = readInt(in);
        int totalChunks = readInt(in);

        byte[] result = new byte[totalLength];

        for (int i = 0; i < totalChunks; i++) {
            int chunkIndex = readInt(in);
            int chunkLength = readInt(in);
            if (chunkIndex != i) {
                throw new IOException("Неправильный порядок чанков: ожидался " + i + ", получен " + chunkIndex);
            }

            if (chunkLength > CHUNK_SIZE || chunkLength < 0) {
                throw new IOException("Некорректная длина чанка: " + chunkLength);
            }
            byte[] chunkData = new byte[chunkLength];

            readFully(in, chunkData, 0, chunkLength);

            int destPos = chunkIndex * CHUNK_SIZE;
            System.arraycopy(chunkData, 0, result, destPos, chunkLength);
        }
        return result;
    }

    public static byte[] receiveChunkedNonBlocking(SocketChannel channel) throws IOException {

        ByteBuffer headerBuffer = ByteBuffer.allocate(8);
        readFullyNonBlocking(channel, headerBuffer);
        headerBuffer.flip();

        int totalLength = headerBuffer.getInt();

        int totalChunks = headerBuffer.getInt();

        byte[] result = new byte[totalLength];

        // Читаем каждый чанк
        for (int i = 0; i < totalChunks; i++) {
            // ЧИТАЕМ ЗАГОЛОВОК ЧАНКА (8 БАЙТ: НОМЕР + ДЛИНА)
            ByteBuffer chunkHeader = ByteBuffer.allocate(8);
            readFullyNonBlocking(channel, chunkHeader);
            chunkHeader.flip();

            //  Извлекаем номер чанка
            int chunkIndex = chunkHeader.getInt();

            // Извлекаем длину чанка
            int chunkLength = chunkHeader.getInt();

            // Проверка порядка чанков
            if (chunkIndex != i) {
                throw new IOException("Неправильный порядок чанков: ожидался " + i + ", получен " + chunkIndex);
            }

            // Проверка допустимости длины
            if (chunkLength > CHUNK_SIZE || chunkLength < 0) {
                throw new IOException("Некорректная длина чанка: " + chunkLength);
            }

            ByteBuffer dataBuffer = ByteBuffer.allocate(chunkLength);
            readFullyNonBlocking(channel, dataBuffer);
            dataBuffer.flip();

            dataBuffer.get(result, chunkIndex * CHUNK_SIZE, chunkLength);
        }

        return result;
    }

    private static int readInt(InputStream in) throws IOException {
        // Читаем 4 байта по одному
        int b1 = in.read();  // самый старший байт
        int b2 = in.read();
        int b3 = in.read();
        int b4 = in.read();  // самый младший байт

        if (b1 == -1 || b2 == -1 || b3 == -1 || b4 == -1) {
            throw new IOException("Неожиданный конец потока при чтении int");
        }
        return (b1 << 24) | (b2 << 16) | (b3 << 8) | b4;
    }

    private static void readFully(InputStream in, byte[] buffer, int offset, int length) throws IOException {
        int bytesRead = 0;
        while (bytesRead < length) {
            int read = in.read(buffer, offset + bytesRead, length - bytesRead);

            if (read == -1) {
                throw new IOException("Неожиданный конец потока: прочитано " + bytesRead + " из " + length);
            }

            bytesRead += read;
        }
    }


    private static void readFullyNonBlocking(SocketChannel channel, ByteBuffer buffer) throws IOException {
        int bytesToRead = buffer.remaining();  //сколько байт нужно прочитать
        int bytesRead = 0;

        while (bytesRead < bytesToRead) {
            int read = channel.read(buffer);

            if (read == -1) {
                throw new IOException("Соединение разорвано при чтении");
            }

            if (read == 0) {
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Чтение прервано", e);
                }
            } else {
                bytesRead += read;
            }
        }
    }
}