package server.managers;

// key,id,name,X,Y,date,minimalPoint,difficulty,authorName,height,weight,passportID


import data.*;
import server.Server;

import java.io.*;
import java.time.LocalDate;
import java.util.Map;
import java.util.Scanner;


public class CSVAdapter implements FileSaveLoad {
    private CollectionManager collectionManager;
    private static final String DELIMITER = ",";
    private static final String HEADER = "key,id,name,X,Y,date,minimalPoint,difficulty,authorName,height,weight,passportID";

    public CSVAdapter() {
        this.collectionManager = Server.colman;
    }


    @Override
    public void load(String filename) {
        File file = new File(filename);

        try (Scanner scanner = new Scanner(file)) {
            if (!scanner.hasNextLine()) {
                Server.logger.info("CSV-файл пуст");
                return;
            }

            // Очищаем коллекцию перед загрузкой
            collectionManager.clear();

            // Читаем заголовок
            String header = scanner.nextLine();
            if (!header.equals(HEADER)) {
                Server.logger.warn("Заголовок CSV не соответствует ожидаемому формату");
            }

            int lineNumber = 1;
            // Читаем данные построчно
            while (scanner.hasNextLine()) {
                lineNumber++;
                String line = scanner.nextLine();

                // Пропускаем пустые строки
                if (line.trim().isEmpty()) {
                    continue;
                }

                try {
                    parseCSVLine(line);
                } catch (Exception e) {
                    Server.logger.error("Ошибка парсинга строки " + lineNumber);
                }
            }

            // Обновляем генератор ID
            Generate.setIdi(collectionManager.maxKey() + 1);
            Server.logger.info("Данные успешно загружены из CSV: " + filename);

        } catch (FileNotFoundException e) {
            Server.logger.error("CSV-файл не найден: " + filename);
        } catch (IOException e) {
            Server.logger.error("Ошибка при работе с CSV-файлом: ");
        }
    }


    @Override
    public void save(String filename) {
        try (FileWriter writer = new FileWriter(filename)) {
            // Записываем заголовок
            writer.write(HEADER);
            writer.write("\n");

            // Записываем данные
            for (Map.Entry<Integer, LabWork> entry : collectionManager.getLabWork().entrySet()) {
                String csvLine = convertToCSV(entry.getKey(), entry.getValue());
                writer.write(csvLine);
                writer.write("\n");
            }

            Server.logger.info("Данные успешно сохранены в CSV: " + filename);

        } catch (IOException e) {
            Server.logger.error("Ошибка записи в CSV-файл: " );
        }
    }

    /**
     * Преобразует объект LabWork с ключом в строку CSV.
     * Применяет экранирование для полей, содержащих запятые или кавычки.
     */
    private String convertToCSV(Integer key, LabWork lab) {
        StringBuilder sb = new StringBuilder();

        sb.append(escapeCSV(String.valueOf(key))).append(DELIMITER);
        sb.append(escapeCSV(String.valueOf(lab.getId()))).append(DELIMITER);
        sb.append(escapeCSV(lab.getName())).append(DELIMITER);
        sb.append(escapeCSV(String.valueOf(lab.getCoordinates().getX()))).append(DELIMITER);
        sb.append(escapeCSV(String.valueOf(lab.getCoordinates().getY()))).append(DELIMITER);
        sb.append(escapeCSV(lab.getCreationDate().toString())).append(DELIMITER);
        sb.append(escapeCSV(String.valueOf(lab.getMinimalPoint()))).append(DELIMITER);

        String difficulty = lab.getDifficulty() != null ? lab.getDifficulty().toString() : "";
        sb.append(escapeCSV(difficulty)).append(DELIMITER);

        sb.append(escapeCSV(lab.getAuthor().getName())).append(DELIMITER);
        sb.append(escapeCSV(String.valueOf(lab.getAuthor().getHeight()))).append(DELIMITER);
        sb.append(escapeCSV(String.valueOf(lab.getAuthor().getWeight()))).append(DELIMITER);

        String passport = lab.getAuthor().getPassportID() != null ? lab.getAuthor().getPassportID() : "";
        sb.append(escapeCSV(passport));

        return sb.toString();
    }


    private String escapeCSV(String value) {
        if (value == null) {
            return "";
        }

        boolean needsQuotes = value.contains(DELIMITER) ||
                value.contains("\"") ||
                value.contains("\n") ||
                value.contains("\r");

        if (needsQuotes) {
            value = value.replace("\"", "\"\"");
            return "\"" + value + "\"";
        }

        return value;
    }

    /**
     * Парсит строку CSV и создаёт объект LabWork, добавляя его в коллекцию.
     * Учитывает экранирование кавычками.
     */
    private void parseCSVLine(String line) throws Exception {
        String[] fields = splitCSVLine(line);

        if (fields.length != 12) {
            throw new Exception("Неверное количество полей: " + fields.length + ", ожидается 12");
        }

        try {
            Integer key = Integer.parseInt(fields[0].trim());
            Integer id = Integer.parseInt(fields[1].trim());
            String name = fields[2];

            Float x = Float.parseFloat(fields[3].trim());
            Long y = Long.parseLong(fields[4].trim());
            Coordinates coordinates = new Coordinates(x, y);

            LocalDate date = LocalDate.parse(fields[5].trim());

            Double minimalPoint = Double.parseDouble(fields[6].trim());

            String diffStr = fields[7].trim();
            Difficulty difficulty = diffStr.isEmpty() ? null : Difficulty.valueOf(diffStr);

            String authorName = fields[8];
            Double height = Double.parseDouble(fields[9].trim());
            Double weight = Double.parseDouble(fields[10].trim());

            String passportStr = fields[11].trim();
            String passportID = passportStr.isEmpty() ? null : passportStr;

            Person author = new Person(authorName, height, weight, passportID);

            LabWork labWork = new LabWork.Builder(true)
                    .idS(id)
                    .nameS(name)
                    .coordinatesS(coordinates)
                    .creationDateS(date)
                    .minimalPointS(minimalPoint)
                    .difficultS(difficulty)
                    .authorS(author)
                    .doLab();

            collectionManager.insert(key, labWork);

        } catch (NumberFormatException e) {
            throw new Exception("Ошибка преобразования числа " );
        } catch (IllegalArgumentException e) {
            throw new Exception("Ошибка преобразования enum " );
        }
    }


    private String[] splitCSVLine(String line) {
        java.util.List<String> fields = new java.util.ArrayList<>();
        StringBuilder currentField = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    // Двойные кавычки внутри поля - добавляем одну кавычку
                    currentField.append('"');
                    i++; // пропускаем следующую кавычку
                } else {
                    // Переключаем режим кавычек
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                // Конец поля
                fields.add(currentField.toString());
                currentField = new StringBuilder();
            } else {
                currentField.append(c);
            }
        }

        // Добавляем последнее поле
        fields.add(currentField.toString());

        return fields.toArray(new String[0]);
    }
}

