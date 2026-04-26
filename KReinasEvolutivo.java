import javax.swing.*;
import java.awt.*;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;
import java.util.Random;

public class KReinasEvolutivo {

    // --- SETUP (Lo que el profe va a revisar con lupa) ---
    static final int K = 32; // Tablero de 32x32. Aquí es donde se pone ruda la cosa.
    static final int POP_SIZE = 200; // 200 individuos. Ocupamos banda para no estancarnos.
    static final int MAX_GEN = 5000; // Le bajamos a 5000 para que la compu no muera en el intento y termine rápido.
    static final Random rand = new Random();

    public static void main(String[] args) {
        System.out.println("Iniciando Algoritmo Genético Avanzado para " + K + "-Reinas\n");

        // --- VERSIÓN 1: Cruce OX + Mutación Swap ---
        long totalTimeV1 = 0;
        System.out.println("Ejecutando Versión 1 (Mutación Swap)...");

        // A darle a las 30 corridas de rigor que pidió el profe.
        for (int i = 0; i < 30; i++) {
            long startTime = System.currentTimeMillis();
            runGA(1, null); // Le pasamos null porque aquí nomás queremos sacar el tiempo, nada de archivos.
            long timeTaken = System.currentTimeMillis() - startTime;
            totalTimeV1 += timeTaken;
            // El "chismoso" para ver que la compu siga viva y no se haya trabado
            System.out.println("  Corrida " + (i+1) + "/30 completada en " + timeTaken + " ms");
        }
        double avgTimeV1 = totalTimeV1 / 30.0;
        System.out.println("-> Versión 1 - Tiempo promedio en 30 corridas: " + avgTimeV1 + " ms\n");

        // --- VERSIÓN 2: Cruce OX + Mutación Inversión ---
        long totalTimeV2 = 0;
        System.out.println("Ejecutando Versión 2 (Mutación por Inversión)...");

        // Otras 30 corridas para comparar.
        for (int i = 0; i < 30; i++) {
            long startTime = System.currentTimeMillis();
            runGA(2, null);
            long timeTaken = System.currentTimeMillis() - startTime;
            totalTimeV2 += timeTaken;
            System.out.println("  Corrida " + (i+1) + "/30 completada en " + timeTaken + " ms");
        }
        double avgTimeV2 = totalTimeV2 / 30.0;
        System.out.println("-> Versión 2 - Tiempo promedio en 30 corridas: " + avgTimeV2 + " ms\n");

        // --- EXPORTAR DATOS PARA EXCEL (El truco del PDF) ---
        System.out.println("Generando archivos CSV para las gráficas de Excel...");
        // Vamos a correr el algoritmo una vez mas pa pasarlos a excel como el profe xddd
        int[] ultimaSolucionV1 = runGA(1, "grafica_v1.csv");
        int[] ultimaSolucionV2 = runGA(2, "grafica_v2.csv");
        System.out.println("¡Archivos 'grafica_v1.csv' y 'grafica_v2.csv' creados con éxito!\n");

        System.out.println("Desplegando la mejor solución encontrada en interfaz gráfica...");

        // Levantamos la ventanita para apantallar al profe al final.
        if (ultimaSolucionV2 != null) {
            mostrarTablero(ultimaSolucionV2, "Solución " + K + "-Reinas Óptima (Mejor Aproximación)");
        }
    }

    // --- MOTOR DEL ALGORITMO GENÉTICO (Donde pasa la magia) ---
    // Si le mandamos un nombre en csvFilename, guarda los datos. Si es null, se hace pato y no guarda nada.
    public static int[] runGA(int version, String csvFilename) {
        int[][] population = new int[POP_SIZE][K];
        StringBuilder csvData = new StringBuilder(); // Aquí vamos armando el texto para el Excel

        // Cabeceras de la tablita de Excel
        if (csvFilename != null) {
            csvData.append("Generacion,AptitudPromedio\n");
        }

        // 1. Inicialización (El truco de la Permutación)
        // Llenamos el arreglo del 0 al 31 pa que no haya reinas en la misma fila ni columna.
        for (int i = 0; i < POP_SIZE; i++) {
            int[] board = new int[K];
            for (int j = 0; j < K; j++) board[j] = j;

            // Le damos una campechaneada (Shuffle) para mezclar el ADN
            for (int j = 0; j < K; j++) {
                int swapIndex = rand.nextInt(K);
                int temp = board[j];
                board[j] = board[swapIndex];
                board[swapIndex] = temp;
            }
            population[i] = board;
        }

        int generation = 0;
        while (generation < MAX_GEN) {
            int bestFitness = Integer.MAX_VALUE;
            int bestIndex = -1;
            int[] fitnesses = new int[POP_SIZE];
            double totalConflicts = 0; // Pa' sacar el promedio de todos los batos

            // 2. El Juez (Checamos qué tan bien o mal andan)
            for (int i = 0; i < POP_SIZE; i++) {
                fitnesses[i] = calculateConflicts(population[i]);
                totalConflicts += fitnesses[i]; // Vamos sumando los choques

                // Guardamos al menos peor
                if (fitnesses[i] < bestFitness) {
                    bestFitness = fitnesses[i];
                    bestIndex = i;
                }
            }

            // --- ARMANDO LOS DATOS PARA LA GRÁFICA (Aptitud de 0 a 1) ---
            if (csvFilename != null) {
                double avgConflicts = totalConflicts / POP_SIZE;
                double maxConflicts = K * (K - 1); // La fórmula del profe para el peor caso
                double aptitud = 1.0 - (avgConflicts / maxConflicts);

                // Le metemos la fila al CSV: Generacion, Aptitud
                csvData.append(generation).append(",").append(aptitud).append("\n");
            }

            // Si llegamos a 0 choques, cortamos por lo sano.
            if (bestFitness == 0) {
                if (csvFilename != null) guardarCSV(csvFilename, csvData.toString());
                return population[bestIndex];
            }

            // 3. Armar la nueva generación
            int[][] newPopulation = new int[POP_SIZE][K];
            // Elitismo: Pasamos al más chingón directo a la siguiente ronda.
            newPopulation[0] = population[bestIndex].clone();

            for (int i = 1; i < POP_SIZE; i++) {
                int[] parent1 = selectParent(population, fitnesses);
                int[] parent2 = selectParent(population, fitnesses);

                // Cruce OX a fuerza, pa no meter números repetidos y que no truene la permutación.
                int[] child = crossoverOX(parent1, parent2);

                // Dependiendo de la versión, le metemos su respectiva mutación
                if (version == 1) {
                    mutateSwap(child);
                } else {
                    mutateInversion(child);
                }
                newPopulation[i] = child;
            }
            population = newPopulation;
            generation++;
        }

        // Si se nos acabaron las vidas (generaciones), guardamos el Excel y regresamos lo mejor que sacamos.
        if (csvFilename != null) guardarCSV(csvFilename, csvData.toString());
        return population[0];
    }

    // --- FUNCIÓN PARA ESCRIBIR EL ARCHIVO ---
    // Puro código de Java pa aventar el string a un archivo en el disco.
    public static void guardarCSV(String filename, String data) {
        try {
            FileWriter writer = new FileWriter(filename);
            writer.write(data);
            writer.close();
        } catch (IOException e) {
            System.out.println("Error al guardar el CSV: " + e.getMessage());
        }
    }

    // --- EL JUEZ (Función de Fitness) ---
    public static int calculateConflicts(int[] board) {
        int conflicts = 0;
        for (int i = 0; i < K; i++) {
            for (int j = i + 1; j < K; j++) {
                // El truquito: como es permutación, puro choque diagonal nos importa.
                if (Math.abs(board[i] - board[j]) == Math.abs(i - j)) {
                    conflicts++;
                }
            }
        }
        return conflicts;
    }

    // --- SELECCIÓN ---
    // Agarramos a dos al azar y se dan un tiro. El que tenga menos choques pasa.
    public static int[] selectParent(int[][] population, int[] fitnesses) {
        int index1 = rand.nextInt(POP_SIZE);
        int index2 = rand.nextInt(POP_SIZE);
        return fitnesses[index1] < fitnesses[index2] ? population[index1] : population[index2];
    }

    // --- EL CRUCE (Order Crossover - OX) ---
    public static int[] crossoverOX(int[] p1, int[] p2) {
        int[] child = new int[K];
        Arrays.fill(child, -1);

        int start = rand.nextInt(K);
        int end = rand.nextInt(K);
        if (start > end) { int temp = start; start = end; end = temp; }

        // Heredamos un cacho tal cual del Padre 1
        for (int i = start; i <= end; i++) {
            child[i] = p1[i];
        }

        // Y tapamos los huecos con lo que sobre del Padre 2 sin repetir números
        int p2Index = 0;
        for (int i = 0; i < K; i++) {
            if (child[i] == -1) {
                while (contains(child, p2[p2Index])) {
                    p2Index++;
                }
                child[i] = p2[p2Index];
            }
        }
        return child;
    }

    // Funcioncita auxiliar nomás pa ver si ya traemos ese número o no.
    public static boolean contains(int[] array, int value) {
        for (int j : array) {
            if (j == value) return true;
        }
        return false;
    }

    // --- MUTACIONES ---

    // Mutación V1: Un simple Swap. Agarramos dos posiciones al azar y las volteamos.
    public static void mutateSwap(int[] board) {
        if (rand.nextDouble() < 0.3) {
            int pos1 = rand.nextInt(K);
            int pos2 = rand.nextInt(K);
            int temp = board[pos1];
            board[pos1] = board[pos2];
            board[pos2] = temp;
        }
    }

    // Mutación V2: Inversión. Esto está más pasado de lanza, agarramos un bloque entero y lo volteamos de cabeza.
    // Sirve un montón para sacar al algoritmo de los óptimos locales rápido.
    public static void mutateInversion(int[] board) {
        if (rand.nextDouble() < 0.3) {
            int start = rand.nextInt(K);
            int end = rand.nextInt(K);
            if (start > end) { int temp = start; start = end; end = temp; }

            while (start < end) {
                int temp = board[start];
                board[start] = board[end];
                board[end] = temp;
                start++;
                end--;
            }
        }
    }

    // --- LA INTERFAZ GRÁFICA (Pa amarrar el 100) ---
    public static void mostrarTablero(int[] board, String titulo) {
        JFrame frame = new JFrame(titulo);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(800, 800);
        frame.setLocationRelativeTo(null); // Centrado en la pantalla

        frame.add(new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int cellSize = getWidth() / K;

                for (int i = 0; i < K; i++) {
                    for (int j = 0; j < K; j++) {
                        // Pintamos el cuadriculado como tablero de ajedrez
                        if ((i + j) % 2 == 0) g.setColor(Color.WHITE);
                        else g.setColor(Color.LIGHT_GRAY);
                        g.fillRect(i * cellSize, j * cellSize, cellSize, cellSize);

                        // Plantamos a las reinas en rojo para que resalten macizo
                        if (board[i] == j) {
                            g.setColor(new Color(200, 50, 50));
                            int padding = cellSize / 4;
                            g.fillOval(i * cellSize + padding, j * cellSize + padding, cellSize - (padding*2), cellSize - (padding*2));
                        }
                    }
                }
            }
        });
        frame.setVisible(true);
    }
}