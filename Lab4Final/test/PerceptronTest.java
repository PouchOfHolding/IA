import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.Random;

import org.junit.Test;

/**
 * Testes unitários da classe {@link Perceptron}.
 *
 * <p>Incluem os exemplos feitos à mão nas aulas (AND com w0 = -1.5, w1 = w2 = 1, e a primeira
 * iteração do método do gradiente com os pesos a zero) e uma verificação numérica do gradiente.</p>
 */
public class PerceptronTest {

    private static final double EPS = 1e-9;

    /** Entradas da tabela do AND (x1, x2). */
    private static final double[][] AND_X = {{0, 0}, {0, 1}, {1, 0}, {1, 1}};
    /** Saídas desejadas do AND. */
    private static final double[] AND_D = {0, 0, 0, 1};
    /** Saídas desejadas do XOR (não linearmente separável). */
    private static final double[] XOR_D = {0, 1, 1, 0};

    /** Cria um perceptron vazio. */
    public PerceptronTest() {
    }

    // ------------------------------------------------------------------ sigmoide

    /** g(0) = 0.5 e g tende para 0 e para 1 nos extremos. */
    @Test
    public void sigmoidValoresConhecidos() {
        assertEquals(0.5, Perceptron.sigmoid(0), EPS);
        assertEquals(1 / (1 + Math.exp(-2)), Perceptron.sigmoid(2), EPS);
        assertTrue(Perceptron.sigmoid(50) > 0.999999);
        assertTrue(Perceptron.sigmoid(-50) < 1e-6);
    }

    /** g(-s) = 1 - g(s). */
    @Test
    public void sigmoidSimetrica() {
        for (double s = -6; s <= 6; s += 0.5) {
            assertEquals(1 - Perceptron.sigmoid(s), Perceptron.sigmoid(-s), EPS);
        }
    }

    /** Valores muito negativos não geram NaN (exp a dar infinito). */
    @Test
    public void sigmoidSemOverflow() {
        assertEquals(0.0, Perceptron.sigmoid(-1000), 0.0);
        assertEquals(1.0, Perceptron.sigmoid(1000), 0.0);
    }

    // ------------------------------------------------------------------ construtores

    /** 401 pesos, todos em [-r, r] com r = sqrt(6/402), e não todos iguais. */
    @Test
    public void construtorAleatorioXavier() {
        Perceptron p = new Perceptron(400, new Random(1));
        double[] w = p.getWeights();
        assertEquals(401, w.length);
        assertEquals(400, p.inputCount());
        double r = Math.sqrt(6.0 / 402);
        for (double v : w) {
            assertTrue(v >= -r && v <= r);
        }
        assertNotEquals(w[0], w[1], 0.0);
    }

    /** A mesma seed dá os mesmos pesos; seeds diferentes dão pesos diferentes. */
    @Test
    public void construtorReprodutivel() {
        double[] a = new Perceptron(400, new Random(5)).getWeights();
        double[] b = new Perceptron(400, new Random(5)).getWeights();
        double[] c = new Perceptron(400, new Random(6)).getWeights();
        assertArrayEquals(a, b, 0.0);
        assertNotEquals(a[0], c[0], 0.0);
    }

    /** Número de entradas inválido. */
    @Test(expected = IllegalArgumentException.class)
    public void construtorRejeitaZeroEntradas() {
        new Perceptron(0, new Random(1));
    }

    /** Vetor de pesos demasiado curto. */
    @Test(expected = IllegalArgumentException.class)
    public void construtorRejeitaPesosCurtos() {
        new Perceptron(new double[] {1});
    }

    /** O segundo construtor copia o vetor: alterar o original não altera o perceptron. */
    @Test
    public void construtorComPesosCopia() {
        double[] w = {0.1, 0.2, 0.3};
        Perceptron p = new Perceptron(w);
        w[0] = 99;
        assertEquals(0.1, p.getWeights()[0], 0.0);
    }

    // ------------------------------------------------------------------ cálculo

    /** s = w0 + w1*x1 + w2*x2 (o bias tem x0 = 1). */
    @Test
    public void somaPesada() {
        Perceptron p = new Perceptron(new double[] {0.5, 2, -1});
        assertEquals(0.5 + 2 * 3 - 1 * 4, p.sum(new double[] {3, 4}), EPS);
    }

    /** O limiar é estrito: y = 0.5 dá classe 0. */
    @Test
    public void limiarEstrito() {
        Perceptron zero = new Perceptron(new double[] {0, 0, 0});
        assertEquals(0.5, zero.output(new double[] {1, 1}), EPS);
        assertEquals(0, zero.predict(new double[] {1, 1}));
        Perceptron pos = new Perceptron(new double[] {0.01, 0, 0});
        assertEquals(1, pos.predict(new double[] {1, 1}));
    }

    /** Exemplo das aulas: w0 = -1.5, w1 = w2 = 1 implementa o AND (reta x2 = -x1 + 1.5). */
    @Test
    public void exemploAndDasAulas() {
        Perceptron p = new Perceptron(new double[] {-1.5, 1, 1});
        double[] s = {-1.5, -0.5, -0.5, 0.5};
        for (int i = 0; i < 4; i++) {
            assertEquals(s[i], p.sum(AND_X[i]), EPS);
            assertEquals((int) AND_D[i], p.predict(AND_X[i]));
        }
        assertEquals(1.0, p.accuracy(AND_X, AND_D), EPS);
    }

    /** Entrada com tamanho errado. */
    @Test(expected = IllegalArgumentException.class)
    public void somaRejeitaTamanhoErrado() {
        new Perceptron(new double[] {0, 0, 0}).sum(new double[] {1});
    }

    // ------------------------------------------------------------------ método do gradiente

    /**
     * Exemplo das aulas: pesos a zero, η = 0.1, dados do AND. Todos os y são 0.5, logo
     * ∂E/∂w1 = ∂E/∂w2 = 0 e só o bias muda: w0 = 0 - 0.1 * 0.0625 = -0.00625.
     */
    @Test
    public void primeiraIteracaoComPesosZero() {
        Perceptron p = new Perceptron(new double[] {0, 0, 0});
        double mse = p.passoGradiente(AND_X, AND_D, 0.1);
        double[] w = p.getWeights();
        assertEquals(-0.00625, w[0], EPS);
        assertEquals(0.0, w[1], EPS);
        assertEquals(0.0, w[2], EPS);
        assertEquals(0.25, mse, EPS);              // (1/4) * 4 * 0.5^2
    }

    /** Exemplo à mão com 2 exemplos e pesos (0.1, 0.2, -0.1), η = 0.5. */
    @Test
    public void iteracaoFeitaAMao() {
        Perceptron p = new Perceptron(new double[] {0.1, 0.2, -0.1});
        double[][] x = {{1, 0}, {1, 1}};
        double[] d = {0, 1};
        double mse = p.passoGradiente(x, d, 0.5);
        double[] w = p.getWeights();
        assertEquals(0.0928, w[0], 1e-4);
        assertEquals(0.1928, w[1], 1e-4);
        assertEquals(-0.0722, w[2], 1e-4);
        assertEquals(0.2664, mse, 1e-4);
    }

    /**
     * A atualização feita por passoGradiente coincide com -η vezes o gradiente numérico de
     * E = 1/(2N) Σ (d - y)^2, calculado por diferenças finitas centrais.
     */
    @Test
    public void gradienteIgualAoNumerico() {
        Random rng = new Random(3);
        int n = 5;
        int m = 20;
        double[][] x = new double[m][n];
        double[] d = new double[m];
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                x[i][j] = rng.nextDouble();
            }
            d[i] = rng.nextBoolean() ? 1 : 0;
        }
        Perceptron p = new Perceptron(n, rng);
        double[] w0 = p.getWeights();
        double eta = 0.3;
        p.passoGradiente(x, d, eta);
        double[] w1 = p.getWeights();
        double h = 1e-6;
        for (int j = 0; j <= n; j++) {
            double[] plus = w0.clone();
            double[] minus = w0.clone();
            plus[j] += h;
            minus[j] -= h;
            double ePlus = new Perceptron(plus).mse(x, d) / 2;   // E = MSE / 2
            double eMinus = new Perceptron(minus).mse(x, d) / 2;
            double grad = (ePlus - eMinus) / (2 * h);
            assertEquals(w0[j] - eta * grad, w1[j], 1e-8);
        }
    }

    /** Dados com tamanhos diferentes. */
    @Test(expected = IllegalArgumentException.class)
    public void passoGradienteRejeitaTamanhosDiferentes() {
        new Perceptron(new double[] {0, 0, 0}).passoGradiente(AND_X, new double[] {0, 1}, 0.1);
    }

    /** O AND é linearmente separável: o treino chega a 100% e o MSE desce. */
    @Test
    public void aprendeAnd() {
        Perceptron p = new Perceptron(2, new Random(1));
        double antes = p.mse(AND_X, AND_D);
        for (int k = 0; k < 5000; k++) {
            p.passoGradiente(AND_X, AND_D, 2.0);
        }
        assertTrue(p.mse(AND_X, AND_D) < antes);
        assertEquals(1.0, p.accuracy(AND_X, AND_D), EPS);
    }

    /** O XOR não é linearmente separável: um perceptron nunca acerta os 4 casos. */
    @Test
    public void naoAprendeXor() {
        Perceptron p = new Perceptron(2, new Random(1));
        for (int k = 0; k < 5000; k++) {
            p.passoGradiente(AND_X, XOR_D, 2.0);
        }
        assertTrue(p.accuracy(AND_X, XOR_D) <= 0.75);
    }

    // ------------------------------------------------------------------ medir sem aprender

    /** mse e accuracy não alteram os pesos. */
    @Test
    public void medirNaoAlteraPesos() {
        Perceptron p = new Perceptron(2, new Random(2));
        double[] antes = p.getWeights();
        p.mse(AND_X, AND_D);
        p.accuracy(AND_X, AND_D);
        assertArrayEquals(antes, p.getWeights(), 0.0);
    }

    /** accuracy devolve uma fração (teste de regressão da divisão inteira). */
    @Test
    public void accuracyFracionaria() {
        Perceptron p = new Perceptron(new double[] {-1.5, 1, 1});   // acerta o AND
        double[] d = {0, 0, 1, 1};                                   // erra só o 3.º caso
        assertEquals(0.75, p.accuracy(AND_X, d), EPS);
    }

    /** MSE conhecido: pesos a zero dão y = 0.5 e (d - y)^2 = 0.25 em todos os casos. */
    @Test
    public void mseConhecido() {
        assertEquals(0.25, new Perceptron(new double[] {0, 0, 0}).mse(AND_X, AND_D), EPS);
    }

    // ------------------------------------------------------------------ pesos

    /** getWeights devolve uma cópia. */
    @Test
    public void getWeightsDevolveCopia() {
        Perceptron p = new Perceptron(new double[] {1, 2, 3});
        p.getWeights()[0] = 99;
        assertEquals(1, p.getWeights()[0], 0.0);
    }

    /** setWeights repõe os pesos (usado pelo early stopping). */
    @Test
    public void setWeightsRepoe() {
        Perceptron p = new Perceptron(2, new Random(1));
        double[] guardados = p.getWeights();
        p.passoGradiente(AND_X, AND_D, 1.0);
        p.setWeights(guardados);
        assertArrayEquals(guardados, p.getWeights(), 0.0);
    }

    /** setWeights com tamanho errado. */
    @Test(expected = IllegalArgumentException.class)
    public void setWeightsRejeitaTamanhoErrado() {
        new Perceptron(new double[] {1, 2, 3}).setWeights(new double[] {1, 2});
    }

    /** save seguido de load devolve exatamente os mesmos pesos. */
    @Test
    public void saveLoad() throws Exception {
        Perceptron p = new Perceptron(400, new Random(9));
        File f = File.createTempFile("pesos", ".txt");
        f.deleteOnExit();
        p.save(f.getPath());
        assertArrayEquals(p.getWeights(), Perceptron.load(f.getPath()).getWeights(), 0.0);
    }
}
