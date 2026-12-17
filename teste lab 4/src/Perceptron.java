import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Random;
import java.util.List;
import java.util.ArrayList;


/**
 * Perceptron com função de ativação sigmoide (logística),
 * treinado pelo método do gradiente (regra delta generalizada) em modo batch
 */
public class Perceptron {

    /**
     * Limiar de decisão aplicado à saída da sigmoide
     */
    public static final double THRESHOLD = 0.5; //limiar de decisão (igual para todos os perceptons e nunca muda

    /**
     * Pesos: w[0] é o bias e w[j] é o peso da entrada xj (j = 1..n).
     */
    private final double[] w; // os pesos


    // nInputs é o nº de entradas n (ou seja 400, pq as imagens são de 20x20)
    //rng é o gerador de nºs aletorios
    /**
     * Cria um perceptron com pesos iniciais aleatórios pequenos (inicialização de Xavier/Glorot):
     * cada peso é amostrado de Uniforme(-r, r), com r = sqrt(6 / (Nin + Nout))
     * @param nInputs número de entradas n (400 para imagens 20x20), sem contar o bias
     * @param rng gerador de números aleatórios (seed fixa para resultados reprodutíveis)
     */
    public Perceptron(int nInputs, Random rng){

        if(nInputs <=0) throw new IllegalArgumentException();

        w = new double [nInputs +1]; //400 +1 = 401

        double r = Math.sqrt(6.0 / ((nInputs + 1) +1));  // aprox 0.122

        for(int j =0; j < w.length; j++){

            w[j] = -r + 2 * r * rng.nextDouble();  //um valor aletorio ente "-r a r"
        }
    }


    //2º construtor: cria um perceptron com pesos já conhecidos. "neuronio que já aprendeu"
    //clone() faz uma cópia

    /**
     * Cria um perceptron com pesos já conhecidos (o vetor é copiado)
     * @param weights pesos, com o bias na posição 0
     */
    public Perceptron(double[] weights){

        if(weights == null || weights.length < 2) throw new IllegalArgumentException();

        w = weights.clone();

    }


    //é a soma pesada
    //exmpl da aula: W0 +w1.x1 +w2.x2 ... w400.x400
    // x0 é sempre 1
    /**
     * Soma pesada das entradas
     * @param x entradas (sem o x0 = 1, que é tratado aqui)
     * @return a soma s
     */
    public double sum(double[] x){
        checkInput(x);

        double s = w[0]; //somamos o w0 por isso é que inicializamos

        for(int j = 1; j < w.length; j++){

            s += w[j] * x[j-1];
        }

        return s;
    }


    //a função do sigmoid (y)  ->  ( 1 / (1 + e^(-s)) )

    /**
     * Função logística
     * @param s soma pesada
     * @return 1 / (1 + e^(-s)), em (0, 1)
     */
    public static double sigmoid (double s){

        return ( 1.0 / (1.0 + Math.exp(-s)));
    }


    //este é o "y" da tabela

    /**
     * Saída do perceptron: y = g(s)
     * @param x entradas
     * @return aída em (0, 1); quanto mais perto de 1, mais o perceptron considera que é um 8
     */
    public double output(double[] x){

        return sigmoid(sum(x));
    }

    //este é o "yfinal" da tabela

    /**
     * Classe prevista: 1 (dígito 8) se a saída for maior do que o limiar, 0 (dígito 3) caso contrário
     * @param x entradas
     * @return 0 ou 1
     */
    public int predict(double[] x){

        //ver gráfico das fts para perceberem melhor
        //output(x) calcula g(s) (a formula do sigmoide) , que dá um numeor entre 0 e 1
        //isto significa que se o ouput que der for maior que 0.5 é true (1), caso contrário é false (0)
        // 1 é um "8" ; 0 é um "3"
        return output(x) > THRESHOLD ? 1 : 0;
    }


    // x -> imagem de treino;  d -> respostas certas (0 ou 1);   eta  -> a taxem de aprendizagem (o simbolo que parece um n)

    /**
     * Uma iteração (época) do método do gradiente em modo batch:
     * acumula o gradiente de E sobre todos os exemplos e só depois atualiza os pesos, uma vez
     * @param x exemplos de treino, um por linha
     * @param d saídas desejadas (0 ou 1), uma por exemplo
     * @param eta taxa de aprendizagem
     * @return MSE de treino, calculado com os pesos antes da atualização
     */
    public double passoGradiente(double[][] x, double[] d, double eta){

        checkData(x,d);

        int n = x.length; // N exempos

        double[] grad = new double[w.length]; //em cada posição deste array, vai acumular (dE / dWj) de um peso    (d é derivada)

        double e = 0; //acumulador

        for(int i = 0; i < n; i++){

            double y = output(x[i]);
            double erro = d[i] -y; // (d -y)
            e = e + erro * erro;  // e = e + (d -y)^2
            double delta = erro * y * (1-y);  // (d-y) . S'(s)
            grad[0] -= delta;  // x0

            for(int j= 1; j < w.length; j++){
                grad[j] -= delta * x[i][j-1];  //xj
            }
        }

        for(int j= 0; j < w.length; j++){
            w[j] = w[j] - eta * grad[j] /n;  // wj[k+1] = wj[k] - n . dE/dwj
        }

        return (e / n);
    }

    //o erro
    //x são os exemplos e d são as saídas
    /**
     * Erro quadrático médio num conjunto de dados, sem alterar os pesos
     * @param x exemplos
     * @param d saídas desejadas
     * @return (1/N) Σ (d - y)^2
     */
    public double mse(double[][] x, double[] d){

        checkData(x,d);
        double e = 0;
        for(int i = 0; i < x.length; i++){
            double erro = d[i] - output(x[i]);
            e = e + erro * erro;
        }

        return (e / x.length);

    }


    //fração de exemplos bem classificados

    /**
     * Fração de exemplos bem classificados
     * @param x exemplos
     * @param d saídas desejadas (0 ou 1)
     * @return accuracy em [0, 1]
     */
    public double accuracy(double[][] x, double[] d){

        checkData(x,d);
        int ok = 0;
        for(int i= 0; i < x.length; i++){
            if(predict(x[i]) == (int)d[i]) ok++;
        }

        return (double) ok / x.length;  //"accuracy entre 0 e 1"
    }

    //retorna cópia dos pesos

    /**
     * evolve uma cópia dos pesos (bias na posição 0)
     * @return cópia dos pesos
     */
    public double[] getWeights(){ return w.clone();}


    //substituiu os pesos atuais (usado pelo early stopping para repor os melhores pesos)

    /**
     * Substitui os pesos atuais (usado pelo early stopping para repor os melhores pesos)
     * @param weights novos pesos, com o mesmo tamanho
     */
    public void setWeights(double[] weights){  //weights -> novos pesos

        if(weights.length != w.length) throw new IllegalArgumentException();

        System.arraycopy(weights, 0, w, 0, w.length);
    }


    //retorna o nº de enttradas n
    /**
     * Número de entradas n (sem o bias)
     * @return n
     */
    public int inputCount(){
        return w.length -1;
    }

    //Verificações

    /**
     * Verifica que uma entrada tem exatamente n valores
     * @param x entradas
     */
    private void checkInput(double[] x){

        if( x == null || x.length != w.length -1) throw new IllegalArgumentException();
    }

    //verificações

    /**
     * Verifica que há tantas saídas desejadas como exemplos, e que o conjunto não está vazio
     * @param x exemplos
     * @param d saídas desejadas
     */
    private void checkData(double[][] x, double[] d){

        if(x.length != d.length || x.length == 0) throw new IllegalArgumentException();
    }



    //guarda os pesos num ficheiro de texto, um por linha
    // path -> ficheiro de saída

    /**
     * Guarda os pesos num ficheiro de texto, um por linha (bias primeiro)
     * @param path ficheiro de saída
     * @throws IOException se não for possível escrever
     */
    public void save(String path) throws IOException {

        try (BufferedWriter out = Files.newBufferedWriter(Paths.get(path), StandardCharsets.UTF_8)) {

            for (double v : w) {
                out.write(Double.toString(v));
                out.newLine();
            }
        }
    }


    //Lê um perceptron guardado  com save (o método acima)
    //path -> ficheiro com um peso por linha
    //retorna o percepton com esses pesos

    /**
     * Lê um perceptron guardado com save(String)
     * @param path ficheiro com um peso por linha
     * @return perceptron com esses pesos
     * @throws IOException se não for possível ler
     */
    public static Perceptron load(String path) throws IOException {
        List<Double> values = new ArrayList<>();

        try (BufferedReader in = Files.newBufferedReader(Paths.get(path), StandardCharsets.UTF_8)) {

            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty()) values.add(Double.parseDouble(line));
            }
        }
        double[] weights = new double[values.size()];

        for (int j = 0; j < weights.length; j++) {
            weights[j] = values.get(j);
        }
        return new Perceptron(weights);
    }








}
