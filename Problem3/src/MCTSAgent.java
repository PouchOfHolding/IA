import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Agent que escolhe o seu movimento ("move") com o Montee Carlo Tree Search (two-agent game)
 * O jogador que se move quando "play()" é chamddo de MAX, o oponente é MIN
 * As vitórias são sempre contados do ponto den vista de MAX (empate = 0.5)
 */
public class MCTSAgent{
    /**
     * Um nó da search tree.
     */
    static class Node {
        final Ilayout layout;   // Configuration representada por este nó
        final Node parent;      // null para a root
        final int move;         // posição jogada para chegar a este nó ( -1 para a root)
        List<Node> children;    // null = leaf ainda não esperada
        int n;                  // número de simulações contadas neste nó
        double w;               // Vitórias contadas para MAX (empate = 0.5)

        /**
         * Cria um nó ainda sem sucessores e sem simulações
         * @param layout configuração do jogo represntada pelo nó
         * @param parent nó pai, ou null se for raíz (root)
         * @param move posição jogada para chegar a este nó, ou null se for a raiz
         */
        Node(Ilayout layout, Node parent, int move) {
            this.layout = layout;
            this.parent = parent;
            this.move = move;
        }
    }

    static final double C = 0.2;            // exploration parameter (no enunciado especifica: c = 0.2)
    static final long TIME_LIMIT_MS = 200;  // resource: tempo em milissegundos que o agente usa por jogada


    /**
     * Escolhe um posição para jogar (não altera o tabuleiro recebido)
     * @param board o estado do tabuleiro passado como argumento
     * @return o indice da posição escolhida
     */
    static int play(Ilayout board) {
        return play(board, TIME_LIMIT_MS, C, new Random());
    }

    /**
     * Escolhe a posição onde jogar, executando o MCTS durante timeLimitMS milissegundos
     * <p>
     *     Se só existir uma posição livre, devolve-a logo, sem pesquisar. Caso contrário, repete as quattro fases do algoritmo
     *     até o tempo acabar e devolve a posição cujo nó, filho da raiz, tem o maior número de simulações.
     *     Não altera o tabuleiro recebido
     * </p>
     * @param board estado atual do jogo; o jogador com a vez é o agente (MAX)
     * @param timeLimitMs tempo máximo da pesquisa em milissegundos
     * @param c parâmetro de exploração das expressões da política da árvore
     * @param rnd fonte de aleatoriedade usada nas simulações
     * @return o indice da posição escolhida
     */
    static int play(Ilayout board, long timeLimitMs, double c, Random rnd) {
        List<Integer> moves = new ArrayList<>(board.getAvailableMoves());
        if (moves.isEmpty()) throw new IllegalStateException("No moves available.");
        if (moves.size() == 1) return moves.get(0);          // jogada forçada

        Ilayout.ID max = board.getTurn();                    // o agente é MAX
        Node root = new Node(board, null, -1);

        long end = System.currentTimeMillis() + timeLimitMs;
        while (System.currentTimeMillis() < end) {
            Node leaf = select(root, max, c);
            expand(leaf, max, rnd);                          // expansion + simulation + backpropagation
        }

        //devolve a jogada cujo nó tem o maior número de simulações
        Node best = root.children.get(0);
        for (Node child : root.children)
            if (child.n > best.n) best = child;
        return best.move;
    }





    //SELECTION



    /**
     * Fase de seleção (Selection)
     * <p>
     *     Desde da raíz até uma folha, escolhendo em cada nível o melhor filho com bestChild
     * </p>
     * @param root nó de ondem começa a descida
     * @param max jogador que é MAx
     * @param c parâmetro de exploração
     * @return a folha alcançada: um nó ainda não expandido ou um nó sem sucessores
     */
    private static Node select(Node root, Ilayout.ID max, double c) {
        Node node = root;
        while (node.children != null && !node.children.isEmpty())
            node = bestChild(node, max, c);
        return node;
    }

    /**
     * Escolhe o melhor filho de um nó expandido, segunda a política da árvore
     * <p>
     *     Se algum filho ainda não foi visitado, é devolvido logo.
     *     Caso contrárrio, se a vez no nó parent é de MAx, devolve o filho que maximiza "w/n + c*sqrt(ln t /n";
     *     Se é de Min, devolve o que minimiza "w/n - c*sqrt(ln t /n", em que "t" é o numero de simulações do pai
     * @param parent nó expandido e com pelo menos um filho
     * @param max jogador que é MAX
     * @param c parâmetro de exploração
     * @return o filho escolhido
     */
    private static Node bestChild(Node parent, Ilayout.ID max, double c) {
        boolean parentIsMax = (parent.layout.getTurn() == max);

        // um sucessor não visitado é escolhido antes de avaliar qualquer expressão
        for (Node child : parent.children)
            if (child.n == 0) return child;

        Node best = null;
        double bestValue = parentIsMax ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
        for (Node child : parent.children) {
            double exploitation = child.w / child.n;
            double exploration = c * Math.sqrt(Math.log(parent.n) / child.n);
            double value = parentIsMax ? exploitation + exploration
                    : exploitation - exploration;
            if (parentIsMax ? value > bestValue : value < bestValue) {
                bestValue = value;
                best = child;
            }
        }
        return best;
    }




    //EXPANSION



    /**
     * Fase de expansão
     * Acrescenta á folha todos os seus bens sucessores, simula a partir de cada um e dá nos o resultado
     * <p> Se o jogo já terminou no estado da folha, não há nada a expandir: a folha fica com uma lista
     * vazia de filhos e o seu resultado, já conhecido, é retropropagado</p>
     * <p>
     *     O sucessores vêm de Ilayout.children(), por ordem crescente de posição, por isso, o "k"-ésimo sucessor
     *     corresponde á "k"-ésima posição livre depois de ordenada, o que permite guardar em cada nó a jogadada que lhe deu origem
     * </p>
     * @param leaf folha a expandir
     * @param max jogador que é MAX
     * @param rnd fonte de aleatoridade das simulações
     */
    private static void expand(Node leaf, Ilayout.ID max, Random rnd) {
        // nó terminal: nada a expandir, o resultado já é conhecido
        if (leaf.layout.isGameOver()) {
            leaf.children = new ArrayList<>();
            backpropagate(leaf, result(leaf.layout, max));
            return;
        }

        // children() devolve os sucessores por ordem crescentre de posição, tal como "moves"
        List<Integer> moves = new ArrayList<>(leaf.layout.getAvailableMoves());
        Collections.sort(moves);
        List<Ilayout> successors = leaf.layout.children();

        leaf.children = new ArrayList<>();
        for (int k = 0; k < successors.size(); k++) {
            Node child = new Node(successors.get(k), leaf, moves.get(k));
            leaf.children.add(child);
            backpropagate(child, simulate(child.layout, max, rnd));
        }
    }




    //SIMULATION



    /**
     * Fase de simulação
     * Joga movimentos ao acask a partir de "l" até o jogo terminar
     * <p>
     *     Não altera "l", porque cada passo usa um novo estado obtido com Ilayout.children()
     * </p>
     * @param l estado onde começa a simulação
     * @param max jogador que é MAX
     * @param rnd fonte de alteriedade
     * @return o resultado final do ponto de vista de Max
     */
    private static double simulate(Ilayout l, Ilayout.ID max, Random rnd) {
        Ilayout current = l;
        while (!current.isGameOver()) {
            List<Ilayout> succ = current.children();
            current = succ.get(rnd.nextInt(succ.size()));
        }
        return result(current, max);
    }

    /**
     * Resultado de um jogo terminado, do ponto de vista de MAX
     * @param terminal estado em que o jogo terminou
     * @param max jogador que é MAX
     * @return 1 se Max ganhou, 0.5 se houve empate, 0 se MAX perdeu
     */
    private static double result(Ilayout terminal, Ilayout.ID max) {
        Ilayout.ID winner = terminal.getWinner();
        if (winner == Ilayout.ID.Blank) return 0.5;
        return (winner == max) ? 1.0 : 0.0;
    }



    //BACKPROPAGATION



    /**
     * Fase de retropropagação
     * Atualiza o numero de simulações e as vitórias de todos os nós do caminho, desde "node" até á raiz (inclusive)
     * @param node nó de onde partiu a simulação
     * @param result resultado da simulação do ponto de vista de MAX 81, 0.55 ou 0)
     */
    private static void backpropagate(Node node, double result) {
        for (Node m = node; m != null; m = m.parent) {
            m.n++;
            m.w += result;
        }
    }
}