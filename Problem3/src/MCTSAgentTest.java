import static org.junit.Assert.*;

import java.util.Random;
import java.util.Set;

import org.junit.Test;

/**
 * Testes unitários do agente MCTSAgent:
 */
public class MCTSAgentTest {

    private static final long TIME_MS = 100;

    private static Board play(int... moves) {
        Board b = new Board();
        for (int m : moves) b.move(m);
        return b;
    }

    private static int agent(Ilayout b, long seed) {
        return MCTSAgent.play(b, TIME_MS, MCTSAgent.C, new Random(seed));
    }

    @Test
    public void returnsALegalMove() {
        Board[] boards = { new Board(), play(4), play(4, 0), play(0, 1, 2, 4) };
        for (Board b : boards) {
            Set<Integer> free = b.getAvailableMoves();
            int move = agent(b, 1);
            assertTrue("jogada " + move + " não é legal", free.contains(move));
        }
    }

    @Test
    public void doesNotChangeItsArgument() {
        Board b = play(4, 0);
        String before = b.toString();
        Set<Integer> movesBefore = b.getAvailableMoves();
        Ilayout.ID turnBefore = b.getTurn();

        agent(b, 1);

        assertEquals(before, b.toString());
        assertEquals(movesBefore, b.getAvailableMoves());
        assertEquals(turnBefore, b.getTurn());
        assertFalse(b.isGameOver());
    }

    @Test
    public void takesTheImmediateWin() {
        // X tem 0 e 1, O tem 3 e 4; X joga e deve ganhar em 2 (e não bloquear em 5)
        for (long seed = 1; seed <= 5; seed++)
            assertEquals("seed " + seed, 2, agent(play(0, 3, 1, 4), seed));
    }

    @Test
    public void blocksTheOpponentsWin() {
        // X tem 0 e 1 (ameaça 2), O tem 4. Bloquear em 2 empata; qualquer outra jogada perde logo.
        for (long seed = 1; seed <= 5; seed++)
            assertEquals("seed " + seed, 2, agent(play(0, 4, 1), seed));
    }

    @Test
    public void worksForPlayerOToo() {
        // O tem 3 e 4 e ameaça 5; X (0, 1, 8) não ganha; O deve ganhar em 5
        Board b = play(0, 3, 1, 4, 8);
        assertEquals(Ilayout.ID.O, b.getTurn());
        for (long seed = 1; seed <= 5; seed++)
            assertEquals("seed " + seed, 5, agent(b, seed));
    }

    @Test
    public void forcedMoveIsReturnedWithoutSearching() {
        Board b = play(0, 1, 2, 4, 3, 5, 7, 6);              // só resta a posição 8
        assertEquals(1, b.getAvailableMoves().size());
        long start = System.currentTimeMillis();
        int move = MCTSAgent.play(b, 5000, MCTSAgent.C, new Random(1));
        assertEquals(8, move);
        assertTrue("devia responder de imediato", System.currentTimeMillis() - start < 1000);
    }

    @Test(expected = IllegalStateException.class)
    public void throwsWhenThereAreNoMoves() {
        Board full = play(0, 1, 2, 4, 3, 5, 7, 6, 8);        // tabuleiro cheio (empate)
        agent(full, 1);
    }

    @Test
    public void defaultPlayReturnsALegalMove() {
        Board b = play(4);
        assertTrue(b.getAvailableMoves().contains(MCTSAgent.play(b)));
    }

    @Test
    public void winsMostGamesAgainstTheRandomAgent() {
        Random rnd = new Random(7);
        int games = 20, agentWins = 0;
        for (int g = 0; g < games; g++) {
            boolean agentIsX = (g % 2 == 0);
            Board b = new Board();
            while (!b.isGameOver()) {
                boolean xTurn = b.getTurn() == Ilayout.ID.X;
                int move = (xTurn == agentIsX)
                        ? MCTSAgent.play(b, 10, MCTSAgent.C, rnd)
                        : XAgent.play(b);
                b.move(move);
            }
            Ilayout.ID agent = agentIsX ? Ilayout.ID.X : Ilayout.ID.O;
            if (b.getWinner() == agent) agentWins++;
        }
        assertTrue("o agente só ganhou " + agentWins + " de " + games, agentWins >= 16);
    }
}