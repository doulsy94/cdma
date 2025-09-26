// Минимальная реализация мультиплексирования/демультиплексирования CDMA
// Implémentation minimale d'un multiplexage/démultiplexage CDMA
// - Генерируется матрица Адамара (Уолша) размером 8
// - Génère une matrice d'Hadamard (Walsh) de taille 8
// - 4 станции A,B,C,D передают соответственно "GOD","CAT","HAM","SUN"
// - 4 stations A,B,C,D envoient respectivement "GOD","CAT","HAM","SUN"
// - Каждый символ -> 8 бит (MSB-first), бит 1 -> +1, бит 0 -> -1
// - Chaque caractère -> 8 bits (MSB-first), bit 1 -> +1, bit 0 -> -1
// - Каждый бит "расширяется" кодом Уолша (длина 8)
// - Chaque bit est "spread" par le code Walsh (longueur 8)
// - Сигналы всех станций суммируются (канал)
// - Les signaux des stations sont sommés (channel)
// - Декодирование: корреляция принятого сигнала с кодом станции (sign(corr) => бит)
// - Décodage : corrélation du reçu avec le code de la station (sign(corr) => bit)
// - Выводятся исходные и восстановленные слова
// - Affiche les mots reconstitués
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class cdma {

    public static void main(String[] args) {
         // Параметры
        // Paramètres
        final int CODE_LENGTH = 8; // N = 8 чипов (chips) // N = 8 chips
        // Сообщения для станций
        // Messages demandés
        Map<String, String> stationsMessages = new LinkedHashMap<>();
        stationsMessages.put("A", "GOD");
        stationsMessages.put("B", "CAT");
        stationsMessages.put("C", "HAM");
        stationsMessages.put("D", "SUN");

         // Генерация кодов Уолша (матрица Адамара) длиной CODE_LENGTH
        // Générer codes Walsh (Hadamard) de taille CODE_LENGTH
        int[][] hadamard = generateHadamard(CODE_LENGTH);

        // Назначаем первые 4 строки (4 кода) для 4 станций
        // Assigner 4 codes (par ex. lignes 0..3)
        List<int[]> codes = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            codes.add(hadamard[i]);
        }

         // Подготовка: переводим сообщения в биты
        // Préparer structures : bits initiaux et stockage du décodage
        Map<String, int[]> origBits = new LinkedHashMap<>();
        Map<String, Integer> origBitsLength = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : stationsMessages.entrySet()) {
            String name = e.getKey();
            String msg = e.getValue();
            int[] bits = asciiStringToBits(msg); // Перевод ASCII-строки в массив бит // MSB-first per char, 8 bits par char
            origBits.put(name, bits);
            origBitsLength.put(name, bits.length);
        }

         // Определяем максимальную длину (в битах) среди всех станций
        // trouver longueur maximale (en bits) parmi stations
        int maxBits = 0;
        for (int len : origBitsLength.values()) {
            if (len > maxBits) maxBits = len;
        }

         // Будем хранить декодированные биты для каждой станции
        // stockage des bits décodés (chaque station)
        Map<String, List<Integer>> decodedBits = new LinkedHashMap<>();
        for (String name : stationsMessages.keySet()) decodedBits.put(name, new ArrayList<>());

         // Основной цикл: для каждого бита времени
        // Boucle temporelle : pour chaque index de bit (0..maxBits-1)
        for (int bitIndex = 0; bitIndex < maxBits; bitIndex++) {
            // Канал: вектор длиной CODE_LENGTH
            // canal reçu (vecteur de CODE_LENGTH chips)
            int[] r = new int[CODE_LENGTH];
            Arrays.fill(r, 0);

             // Для каждой станции: формируем чипы и суммируем в канал
            // pour chaque station : produire sa trame de chips et sommer
            int stationIdx = 0;
            for (Map.Entry<String, String> e : stationsMessages.entrySet()) {
                String name = e.getKey();
                int[] bits = origBits.get(name);
                int val; // +1 ou -1
                if (bitIndex < bits.length) {
                    val = (bits[bitIndex] == 1) ? +1 : -1;
                } else {
                    // Если сообщение уже закончилось → считаем что станция передаёт «0» (-1)
                    // après la fin du message : convention = envoi de '0' => -1
                    val = -1;
                }
                int[] code = codes.get(stationIdx);
                for (int j = 0; j < CODE_LENGTH; j++) {
                    r[j] += val * code[j];
                }
                stationIdx++;
            }

            // Демультиплексирование: корреляция с кодом каждой станции
            // Décodage : corrélation avec chaque code
            stationIdx = 0;
            for (String name : stationsMessages.keySet()) {
                int[] code = codes.get(stationIdx);
                int corr = 0;
                for (int j = 0; j < CODE_LENGTH; j++) {
                    corr += r[j] * code[j];
                }
                // corr ≈ N * (+1/-1), если нет шума
                // corr devrait être = CODE_LENGTH * s_i (si pas de bruit)
                int decodedBit = (corr > 0) ? 1 : 0;
                decodedBits.get(name).add(decodedBit);

                stationIdx++;
            }
        }

        // Восстанавливаем ASCII-строки из декодированных битов
        // Reconstruction des chaînes (seulement jusqu'à la longueur originale en bits)
        Map<String, String> reconstructed = new LinkedHashMap<>();
        for (String name : stationsMessages.keySet()) {
            int origLen = origBitsLength.get(name);
            List<Integer> bitsList = decodedBits.get(name);

            // prendre seulement origLen bits (en cas d'extraction supplémentaire)
            int[] bitsTrim = new int[origLen];
            for (int i = 0; i < origLen; i++) bitsTrim[i] = bitsList.get(i);
            String s = bitsToAsciiString(bitsTrim);
            reconstructed.put(name, s);
        }

        // Печатаем результат
        // Affichage des résultats
        System.out.println("=== CDMA Demo (N = " + CODE_LENGTH + " chips) ===\n");
        System.out.println("Assigned Walsh codes (first 4 rows) :");
        for (int i = 0; i < 4; i++) {
            System.out.print("code " + i + " : ");
            System.out.println(Arrays.toString(codes.get(i)));
        }
        System.out.println();

        System.out.println("Original messages -> Reconstructed messages");
        for (String name : stationsMessages.keySet()) {
            System.out.printf("%s : %-6s -> %s\n", name, stationsMessages.get(name), reconstructed.get(name));
        }

        // Дополнительно: проверим корреляцию для первого бита
        // Optionnel: vérifier corrélation moyenne attendue pour un bit (ex : bit 0)
        System.out.println("\nVérification rapide (corrélations attendues = ±" + CODE_LENGTH + "):");
        // calculons corrélations pour le premier bitIndex (0)
        int[] r0 = new int[CODE_LENGTH];
        Arrays.fill(r0, 0);
        int idx = 0;
        for (String name : stationsMessages.keySet()) {
            int[] bits = origBits.get(name);
            int val = (bits.length > 0 && bits[0] == 1) ? +1 : -1;
            int[] code = codes.get(idx);
            for (int j = 0; j < CODE_LENGTH; j++) r0[j] += val * code[j];
            idx++;
        }
        idx = 0;
        for (String name : stationsMessages.keySet()) {
            int[] code = codes.get(idx);
            int corr = 0;
            for (int j = 0; j < CODE_LENGTH; j++) corr += r0[j] * code[j];
            System.out.printf("Station %s : corr(first bit) = %d\n", name, corr);
            idx++;
        }

        System.out.println("\nTerminé.");
    }

    // Генерация матрицы Адамара (значения +1/-1), размер n (степень двойки)
    // Génère une matrice d'Hadamard (valeurs +1/-1) de taille n (n power of two)
    public static int[][] generateHadamard(int n) {
        if (n <= 0 || (n & (n - 1)) != 0) {
            throw new IllegalArgumentException("n must be a power of two and > 0");
        }
        int[][] H = new int[n][n];
        H[0][0] = 1;
        int size = 1;
        while (size < n) {
            // construire H_{2*size} à partir de H_size
            for (int i = 0; i < size; i++) {
                for (int j = 0; j < size; j++) {
                    H[i][j] = H[i][j]; // déjà
                    H[i + size][j] = H[i][j];
                    H[i][j + size] = H[i][j];
                    H[i + size][j + size] = -H[i][j];
                }
            }
            size *= 2;
        }
        return H;
    }
    // Перевод ASCII-строки в массив бит (MSB-first, 8 бит на символ)
    // Convertit une chaîne ASCII en tableau d'euros bits MSB-first (8 bits par char)
    public static int[] asciiStringToBits(String s) {
        List<Integer> bits = new ArrayList<>();
        for (char c : s.toCharArray()) {
            for (int b = 7; b >= 0; b--) {
                int bit = ((c >> b) & 1);
                bits.add(bit);
            }
        }
        // convertir List<Integer> -> int[]
        int[] arr = new int[bits.size()];
        for (int i = 0; i < bits.size(); i++) arr[i] = bits.get(i);
        return arr;
    }
    // Перевод массива бит (MSB-first, кратен 8) в строку ASCII
    // Convertit bits (MSB-first sequence, multiple of 8) vers chaîne ASCII
    public static String bitsToAsciiString(int[] bits) {
        if (bits.length % 8 != 0) {
            // si pas multiple de 8, on tronque le dernier octet partiel
            // (mais dans notre usage, on donne toujours un multiple de 8)
        }
        StringBuilder sb = new StringBuilder();
        int bytes = bits.length / 8;
        for (int i = 0; i < bytes; i++) {
            int val = 0;
            for (int b = 0; b < 8; b++) {
                val = (val << 1) | (bits[i * 8 + b] & 1); // MSB-first
            }
            sb.append((char) val);
        }
        return sb.toString();
    }
}
