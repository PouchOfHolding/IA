import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Random;


/**
 * Treina vários perceptrões (um por seed), com divisão treino/validação 80/20,
 * data augmentation e early stopping pelo MSE de validação, e fica com o perceptron com o menor MSE de validação
 */
public class Lab4 {

    /**
     * Taxa de aprendizagem η (propriedade eta, por omissão 2.0)
     */
    static final double ETA = Double.parseDouble(System.getProperty("eta", "2.0"));

    /**
     * Número máximo de épocas, isto é, de iterações k (propriedade epochs, por omissão 5000)
     */
    static final int MAX_EPOCHS = Integer.parseInt(System.getProperty("epochs", "5000"));

    /**
     * Paciência do early stopping: pára ao fim de tantas épocas sem melhorar o MSE de validação (por omissão 200)
     */
    static final int PATIENCE = Integer.parseInt(System.getProperty("patience", "200"));

    /**
     * Fração dos dados usada para treino; o resto é validação
     */
    static final double TRAIN_FRACTION = 0.8;

    /**
     * Cópias aumentadas de cada imagem de treino (0 = sem data augmentation)
     */
    static final int TRAIN_COPIES = Integer.parseInt(System.getProperty("trainCopies", "4"));

    /**
     * Cópias aumentadas de cada imagem de validação, com seed fixa, para imitar o conjunto de avaliação
     */
    static final int VAL_COPIES = Integer.parseInt(System.getProperty("valCopies", "2"));

    /**
     * Seeds a experimentar; fica o perceptron com menor MSE de validação
     */
    static final long[] SEEDS = {1, 2, 3, 4, 5};

    /**
     * Classe só com métodos estáticos: não se criam instâncias
     */
    private Lab4() {
    }

    /**
     * Resultado de um treino completo com uma seed
     */
    static final class Run {

        /**
         * Seed usada neste treino
         */
        long seed;

        /**
         * Época (a contar de 1) com o menor MSE de validação
         */
        int bestEpoch;

        /**
         * Menor MSE de validação obtido
         */
        double bestValMse;

        /**
         * Pesos da melhor época
         */
        double[] bestWeights;

        /**
         * MSE de treino em cada época
         */
        double[] trainHistory;

        /**
         * MSE de validação em cada época
         */
        double[] valHistory;

        /**
         * Número de épocas efetivamente corridas até ao early stopping
         */
        int epochsRun;

        /**
         * Accuracy no treino com os melhores pesos
         */
        double trainAcc;

        /**
         * Accuracy na validação com os melhores pesos
         */
        double valAcc;
    }


    /**
     * Ponto de entrada: lê e prepara os dados, treina com cada seed,
     * guarda o melhor perceptron e, se existir o conjunto de avaliação, escreve a submissão para o Kaggle
     * @param args opcional: caminhos de dataset.csv, labels.csv e evalX.csv, por esta ordem
     * @throws IOException se algum ficheiro não puder ser lido ou escrito
     */
    public static void main(String[] args) throws IOException {
        String dataPath = args.length > 0 ? args[0] : "dataset.csv";
        String labelPath = args.length > 1 ? args[1] : "labels.csv";
        String evalPath = args.length > 2 ? args[2] : "evalX.csv";

        // 1. ler e preparar os dados: clip a [0, 1] e labels 3 -> 0, 8 -> 1
        double[][] x = CsvUtils.clip01(CsvUtils.readMatrix(dataPath));
        double[] d = CsvUtils.encodeLabels(CsvUtils.readLabels(labelPath));
        System.out.printf("%d imagens, %d pixeis cada%n", x.length, x[0].length);
        System.out.printf("eta=%.3f  maxEpocas=%d  paciencia=%d  copias treino=%d  copias validacao=%d%n%n",
                ETA, MAX_EPOCHS, PATIENCE, TRAIN_COPIES, VAL_COPIES);

        // 2. treinar com várias seeds e ficar com a melhor
        Run best = null;
        for (long seed : SEEDS) {
            Run run = train(x, d, seed);
            System.out.printf("seed %d: melhor epoca %4d de %4d | MSE val %.5f | acc treino %.4f | acc val %.4f%n",
                    run.seed, run.bestEpoch, run.epochsRun, run.bestValMse, run.trainAcc, run.valAcc);
            if (best == null || run.bestValMse < best.bestValMse) {
                best = run;
            }
        }
        System.out.printf("%nMelhor: seed %d (MSE val %.5f, acc val %.4f)%n", best.seed, best.bestValMse, best.valAcc);

        // 3. guardar resultados
        writeHistory("mse_history.csv", best);
        Perceptron perceptron = new Perceptron(best.bestWeights);
        perceptron.save("best_weights.txt");
        System.out.println("Escrito mse_history.csv e best_weights.txt");

        // 4. submissão para o Kaggle (se o conjunto de avaliação existir)
        if (new File(evalPath).exists()) {
            double[][] evalX = CsvUtils.clip01(CsvUtils.readMatrix(evalPath));
            int[] labels = new int[evalX.length];
            for (int i = 0; i < evalX.length; i++) {
                labels[i] = perceptron.predict(evalX[i]);
            }
            CsvUtils.writeSubmission("submission.csv", labels);
            System.out.printf("Escrito submission.csv (%d linhas)%n", labels.length);
        } else {
            System.out.println("(" + evalPath + " nao encontrado: submissao nao gerada)");
        }
    }


    /**
     * Treina um perceptron com uma seed: divisão aleatória, data augmentation, método do gradiente e early stopping.
     * No fim, repõe os pesos da época com menor MSE de validação
     * @param x imagens (já com clip a [0, 1])
     * @param d saídas desejadas (0 ou 1)
     * @param seed seed para a divisão, a augmentation e os pesos iniciais
     * @return resultado do treino, com os melhores pesos
     */
    static Run train(double[][] x, double[] d, long seed) {
        Random rng = new Random(seed);

        // divisão treino/validação disjunta e aleatória (labels.csv está ordenado!)
        int[][] split = CsvUtils.trainValidationSplit(x.length, TRAIN_FRACTION, rng);
        double[][] xTrain = CsvUtils.selectRows(x, split[0]);
        double[] dTrain = CsvUtils.selectRows(d, split[0]);
        double[][] xVal = CsvUtils.selectRows(x, split[1]);
        double[] dVal = CsvUtils.selectRows(d, split[1]);

        // data augmentation, sempre DEPOIS da divisão
        Augmentation.Dataset train = Augmentation.augmentDataset(xTrain, dTrain, TRAIN_COPIES, rng);
        Augmentation.Dataset val = Augmentation.augmentDataset(xVal, dVal, VAL_COPIES, new Random(1000 + seed));

        Perceptron p = new Perceptron(x[0].length, rng);
        Run run = new Run();
        run.seed = seed;
        run.trainHistory = new double[MAX_EPOCHS];
        run.valHistory = new double[MAX_EPOCHS];
        run.bestValMse = Double.POSITIVE_INFINITY;
        run.bestWeights = p.getWeights();

        int epoch = 0;
        while (epoch < MAX_EPOCHS) {
            p.passoGradiente(train.x, train.t, ETA);
            double trainMse = p.mse(train.x, train.t);
            double valMse = p.mse(val.x, val.t);
            run.trainHistory[epoch] = trainMse;
            run.valHistory[epoch] = valMse;
            epoch++;
            if (valMse < run.bestValMse) {                // novo mínimo: guardar os pesos
                run.bestValMse = valMse;
                run.bestEpoch = epoch;
                run.bestWeights = p.getWeights();
            } else if (epoch - run.bestEpoch >= PATIENCE) {  // early stopping
                break;
            }
        }
        run.epochsRun = epoch;

        p.setWeights(run.bestWeights);                    // repor os melhores pesos
        run.trainAcc = p.accuracy(train.x, train.t);
        run.valAcc = p.accuracy(val.x, val.t);
        return run;
    }

    /**
     * Escreve a evolução do MSE (treino e validação) por época num csv
     * @param path ficheiro de saída
     * @param run treino a guardar
     * @throws IOException se não for possível escrever
     */
    static void writeHistory(String path, Run run) throws IOException {
        try (BufferedWriter out = Files.newBufferedWriter(Paths.get(path), StandardCharsets.UTF_8)) {
            out.write("epoch,train_mse,val_mse");
            out.newLine();
            for (int k = 0; k < run.epochsRun; k++) {
                out.write((k + 1) + "," + run.trainHistory[k] + "," + run.valHistory[k]);
                out.newLine();
            }
        }
    }

}
