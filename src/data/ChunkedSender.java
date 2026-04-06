package data;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;



public class ChunkedSender {

    private static final int CHUNK_SIZE = 8192;

    public static void sendChunked(OutputStream out, byte[] data) throws IOException {

        int totalChunks = (data.length + CHUNK_SIZE - 1) / CHUNK_SIZE;

        writeInt(out, data.length); //длина сообщения

        writeInt(out, totalChunks); //количество чанков

        // каждый чанк по очереди
        for (int chunkIndex = 0; chunkIndex < totalChunks; chunkIndex++) {
            int offset = chunkIndex * CHUNK_SIZE;
            // Для последнего чанка берем остаток, для остальных - полный 8192
            int chunkLength = Math.min(CHUNK_SIZE, data.length - offset);

            // номер чанка
            writeInt(out, chunkIndex);

            // длина чанка
            writeInt(out, chunkLength);

            // данные чанка
            out.write(data, offset, chunkLength);
            out.flush();
        }
    }

    public static void sendChunkedNonBlocking(SocketChannel channel, byte[] data) throws IOException {
        int totalChunks = (data.length + CHUNK_SIZE - 1) / CHUNK_SIZE;

        ByteBuffer headerBuffer = ByteBuffer.allocate(8);

        // Кладем в буфер общую длину данных
        headerBuffer.putInt(data.length);

        // Кладем в буфер количество чанков
        headerBuffer.putInt(totalChunks);

        // Переключаем буфер из режима ЗАПИСИ в режим ЧТЕНИЯ
        headerBuffer.flip();

        // отправляем заголовок
        writeFullyNonBlocking(channel, headerBuffer);

        //  ОТПРАВЛЯЕМ КАЖДЫЙ ЧАНК
        for (int chunkIndex = 0; chunkIndex < totalChunks; chunkIndex++) {
            int offset = chunkIndex * CHUNK_SIZE;
            int chunkLength = Math.min(CHUNK_SIZE, data.length - offset);

            ByteBuffer chunkHeader = ByteBuffer.allocate(8);
            chunkHeader.putInt(chunkIndex);   // номер чанка
            chunkHeader.putInt(chunkLength);  // длина чанка
            chunkHeader.flip();               // переключаем в режим чтения

            writeFullyNonBlocking(channel, chunkHeader);

            ByteBuffer dataBuffer = ByteBuffer.wrap(data, offset, chunkLength);

            writeFullyNonBlocking(channel, dataBuffer);
        }
    }

    private static void writeInt(OutputStream out, int value) throws IOException {
        // (value >> 24) & 0xFF - берем самый старший байт (биты 24-31)
        // >> 24 - сдвиг вправо на 24 бита
        // & 0xFF - обрезаем до одного байта (0-255), на случай если число отрицательное
        out.write((value >> 24) & 0xFF);  // байт 3 (самый старший)

        // (value >> 16) & 0xFF - берем второй байт (биты 16-23)
        out.write((value >> 16) & 0xFF);  // байт 2

        // (value >> 8) & 0xFF - берем третий байт (биты 8-15)
        out.write((value >> 8) & 0xFF);   // байт 1

        // value & 0xFF - берем самый младший байт (биты 0-7)
        out.write(value & 0xFF);          // байт 0 (самый младший)
    }


    private static void writeFullyNonBlocking(SocketChannel channel, ByteBuffer buffer) throws IOException {
        // Пока в буфере остались непрочитанные данные
        while (buffer.hasRemaining()) {
            // Пытаемся отправить данные
            // Возвращает количество реально отправленных байт
            int bytesWritten = channel.write(buffer);

            // Если отправлено 0 байт - канал временно занят
            if (bytesWritten == 0) {
                try {
                    // Даем каналу немного времени (1 миллисекунда)
                    // Без этого цикл может загрузить процессор на 100%
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    // Восстанавливаем статус прерывания потока
                    Thread.currentThread().interrupt();
                    throw new IOException("Отправка прервана", e);
                }
            }
        }
    }
}
