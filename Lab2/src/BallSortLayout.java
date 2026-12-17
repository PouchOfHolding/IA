import java.util.ArrayList;
import java.util.List;

class BallSortLayout implements Ilayout {
    private final int height; // capacidade de cada tubo
    private final int tubes; // número de tubos
    private final char[][] tube; // bola na posição p do tubo t (0 = topo)
    private final int[] size; // número de bolas no tubo t


    public BallSortLayout(String str) { // construtor a partir de uma string
        String[] lines = str.split("\n");
        height = lines.length;
        tubes = lines[0].split(" ").length;
        tube = new char[tubes][height];
        size = new int[tubes];
        for (int row = 0; row < height; row++) {
            String[] cells = lines[row].split(" ");
            for (int t = 0; t < tubes; t++) {
                char c = cells[t].charAt(0);
                if (c != 'E') {
                    int pos = height - 1 - row;      // linha 0 e o topo
                    tube[t][pos] = c;
                    size[t]++;
                }
            }
        }
    }

    private BallSortLayout(BallSortLayout o) {
        height = o.height;
        tubes = o.tubes;
        size = o.size.clone(); // clone do array de tamanhos, é necessário para não partilhar o mesmo array entre layouts diferentes
        tube = new char[tubes][]; // clone do array de tubos, cada tubo é um array de chars
        for (int t = 0; t < tubes; t++) tube[t] = o.tube[t].clone();
    }

    


    // se o movimento for valido, é criado um filho com o movimento aplicado, caso contrário não é criado nenhum filho
    @Override
    public List<Ilayout> children() {
        List<Ilayout> sucs = new ArrayList<>();
        for (int from = 0; from < tubes; from++) {
            if (size[from] == 0) continue;
            char ball = tube[from][size[from] - 1];
            for (int to = 0; to < tubes; to++) {
                if (to == from || size[to] == height) continue;
                if (size[to] > 0 && tube[to][size[to] - 1] != ball) continue;
                BallSortLayout child = new BallSortLayout(this);
                child.size[from]--;
                child.tube[from][child.size[from]] = 0;
                child.tube[to][child.size[to]] = ball;
                child.size[to]++;
                sucs.add(child);
            }
        }
        return sucs;
    }


    // percorre todos os tubos e verifica se cada tubo está vazio ou cheio com bolas do mesmo tipo
    @Override
    public boolean isGoal(Ilayout l) {
        for (int t = 0; t < tubes; t++) {
            if (size[t] == 0) continue;
            if (size[t] != height) return false;
            for (int p = 1; p < height; p++) // começa da posição 1, pois a posição 0 é a primeira bola
                if (tube[t][p] != tube[t][0]) return false; // se alguma bola for diferente da primeira, não é objetivo
        }
        return true;
    }

    @Override
    public double getK() { // custo do movimento, neste caso é sempre 1, pois cada movimento tem o mesmo custo
        return 1.0;
    }


    // contar o num minimo de bolas que tem de ser movidas para que cada tubo tenha bolas do mesmo tipo
    //euristica
    @Override
    public double getH() {
        
        int[] sum = new int[128], max = new int[128];
        int h = 0;
        for (int t = 0; t < tubes; t++) {
            if (size[t] == 0) continue;
            char c = tube[t][0]; // cor da primeira bola do tubo
            int p = 1;
            while (p < size[t] && tube[t][p] == c) p++;
            h += size[t] - p; // as bolas que não são da mesma cor da primeira bola do tubo têm de ser movidas
            sum[c] += p;
            if (p > max[c]) max[c] = p;
        }
        for (int c = 0; c < 128; c++) h += sum[c] - max[c];
        return h;
    }


    // faz o inverso do construtor, ou seja, cria uma string a partir do layout, para poder ser usado no construtor novamente
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int row = 0; row < height; row++) {
            int pos = height - 1 - row;
            for (int t = 0; t < tubes; t++) {
                if (t > 0) sb.append(' ');
                sb.append(pos < size[t] ? tube[t][pos] : 'E');
            }
            sb.append('\n');
        }
        return sb.toString();
    }
     
    @Override
    public boolean equals(Object o) { // compara se dois layouts são iguais, ou seja, se têm o mesmo número de tubos e bolas na mesma posição
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BallSortLayout that = (BallSortLayout) o;
        if (height != that.height || tubes != that.tubes) return false;
        for (int t = 0; t < tubes; t++) {
            if (size[t] != that.size[t]) return false;
            for (int p = 0; p < size[t]; p++)
                if (tube[t][p] != that.tube[t][p]) return false;
        }
        return true;
    }

    /** Devolve um novo layout com a ordem dos tubos invertida (da direita para a esquerda). */
    public BallSortLayout inverterTubos() {
        BallSortLayout inv = new BallSortLayout(this);
        for (int i = 0, j = tubes - 1; i < j; i++, j--) {
            char[] tmpTube = inv.tube[i];
            inv.tube[i] = inv.tube[j];
            inv.tube[j] = tmpTube;

            int tmpSize = inv.size[i];
            inv.size[i] = inv.size[j];
            inv.size[j] = tmpSize;
        }
        return inv;
    }

    /** Imprime os tubos e posições onde aparece a cor c. */
    public void printcor(char c) {
        boolean encontrada = false;
        for (int t = 0; t < tubes; t++) {
            for (int p = 0; p < size[t]; p++) {
                if (tube[t][p] == c) {
                    System.out.println("tubo " + t + ", pos " + p);
                    encontrada = true;
                }
            }
        }
        if (!encontrada) {
            System.out.println("Cor '" + c + "' não encontrada.");
        }
    }

    @Override
    public int hashCode() {
        int h = 1;
        for (int t = 0; t < tubes; t++) {
            h = 31 * h + size[t];
            for (int p = 0; p < size[t]; p++) h = 31 * h + tube[t][p];
        }
        return h;
    }
}












//retornar topo
/*
public char gettop (int t) {
    if (size[t]==0) return 'E';
    return tube[t][size[t]-1];
}*/





    //numero maximo de tubos vazios, por ex, em 3 tubos, so imprime o que tiver maior
   /* public void printemptytubesmax () {
        int max=0;
        for ( int t=0; t<tubes; t++) {
            if (size[t]==0) max++;
        }
        System.out.println("numero maximo de tubos vazios: " + max);
    } */


