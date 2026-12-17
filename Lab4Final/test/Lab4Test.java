import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.List;

import org.junit.BeforeClass;
import org.junit.Test;

/**
 * Testes da classe {@link Lab4} com os dados reais ({@code dataset.csv} e {@code labels.csv}
 * na pasta de trabalho).
 */
public class Lab4Test {

    private static double[][] x;
    private static double[] d;
    private static Lab4.Run run2;

    /** Cria o objeto de teste. */
    public Lab4Test() {
    }

    /**
     * Lê os dados e faz um treino com a seed 2 (o mais curto), partilhado pelos testes.
     *
     * @throws Exception se os ficheiros não puderem ser lidos
     */
    @BeforeClass
    public static void prepara() throws Exception {
        x = CsvUtils.clip01(CsvUtils.readMatrix("dataset.csv"));
        d = CsvUtils.encodeLabels(CsvUtils.readLabels("labels.csv"));
        run2 = Lab4.train(x, d, 2);
    }

    /** Os dados têm 1000 imagens de 400 píxeis em [0, 1] e labels 0/1 equilibradas. */
    @Test
    public void dadosPreparados() {
        assertEquals(1000, x.length);
        assertEquals(400, x[0].length);
        int oitos = 0;
        for (int i = 0; i < x.length; i++) {
            for (double v : x[i]) {
                assertTrue(v >= 0 && v <= 1);
            }
            assertTrue(d[i] == 0 || d[i] == 1);
            oitos += (int) d[i];
        }
        assertEquals(500, oitos);
    }

    /** O early stopping pára exatamente PATIENCE épocas depois da melhor (ou no máximo de épocas). */
    @Test
    public void earlyStoppingConsistente() {
        assertTrue(run2.bestEpoch >= 1 && run2.bestEpoch <= run2.epochsRun);
        assertTrue(run2.epochsRun - run2.bestEpoch == Lab4.PATIENCE
                || run2.epochsRun == Lab4.MAX_EPOCHS);
        assertEquals(run2.bestValMse, run2.valHistory[run2.bestEpoch - 1], 0.0);
        for (int k = 0; k < run2.epochsRun; k++) {
            assertTrue(run2.valHistory[k] >= run2.bestValMse);
        }
    }

    /** Os pesos guardados são os da melhor época e classificam bem a validação. */
    @Test
    public void melhoresPesosBonsResultados() {
        assertEquals(401, run2.bestWeights.length);
        assertTrue(run2.valAcc > 0.8);
        assertTrue(run2.trainAcc > 0.8);
        assertTrue(run2.trainHistory[run2.bestEpoch - 1] < run2.trainHistory[0]);
    }

    /** Com a mesma seed o treino é reprodutível. */
    @Test
    public void treinoReprodutivel() {
        Lab4.Run outro = Lab4.train(x, d, 2);
        assertEquals(run2.bestEpoch, outro.bestEpoch);
        assertArrayEquals(run2.bestWeights, outro.bestWeights, 0.0);
    }

    /**
     * O histórico tem cabeçalho e uma linha por época.
     *
     * @throws Exception se o ficheiro não puder ser escrito ou lido
     */
    @Test
    public void historicoEscrito() throws Exception {
        File f = File.createTempFile("hist", ".csv");
        f.deleteOnExit();
        Lab4.writeHistory(f.getPath(), run2);
        List<String> linhas = Files.readAllLines(f.toPath());
        assertEquals("epoch,train_mse,val_mse", linhas.get(0));
        assertEquals(run2.epochsRun + 1, linhas.size());
        assertTrue(linhas.get(1).startsWith("1,"));
    }
}
