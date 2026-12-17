import static org.junit.Assert.*;

import java.util.HashSet;
import java.util.List;

import org.junit.Test;

/**
 * Testes unitários da classe Board: jogadas, deteção de vencedor, empate e geração de sucessores.
 */
public class BoardTest {

    /** Cria um tabuleiro novo e joga, por ordem, as posições indicadas (X joga primeiro). */
    private static Board play(int... moves) {
        Board b = new Board();
        for (int m : moves) b.move(m);
        return b;
    }

    //estado inicial

    @Test
    public void newBoardHasAllNineMovesAndXStarts() {
        Board b = new Board();
        assertEquals(9, b.getAvailableMoves().size());
        assertEquals(Ilayout.ID.X, b.getTurn());
        assertFalse(b.isGameOver());
    }

    // move()

    @Test
    public void moveOnFreeCellSucceedsAndChangesTurn() {
        Board b = new Board();
        assertTrue(b.move(4));
        assertFalse(b.isBlank(4));
        assertEquals(Ilayout.ID.O, b.getTurn());
        assertEquals(8, b.getAvailableMoves().size());
    }

    @Test
    public void moveOnOccupiedCellReturnsFalseAndKeepsTurn() {
        Board b = play(4);
        assertFalse(b.move(4));
        assertEquals(Ilayout.ID.O, b.getTurn());
        assertEquals(8, b.getAvailableMoves().size());
    }

    @Test(expected = IllegalStateException.class)
    public void moveAfterGameOverThrows() {
        Board b = play(0, 3, 1, 4, 2);   // X ganha na primeira linha
        b.move(8);
    }

    //vencedor

    @Test
    public void xWinsOnEveryRow() {
        // X joga a linha r; O joga na linha seguinte (sem formar linha)
        int[][] rows = { {0, 1, 2}, {3, 4, 5}, {6, 7, 8} };
        int[][] others = { {3, 4}, {0, 1}, {0, 1} };
        for (int r = 0; r < 3; r++) {
            Board b = play(rows[r][0], others[r][0], rows[r][1], others[r][1], rows[r][2]);
            assertTrue("linha " + r, b.isGameOver());
            assertEquals("linha " + r, Ilayout.ID.X, b.getWinner());
        }
    }

    @Test
    public void xWinsOnEveryColumn() {
        int[][] cols = { {0, 3, 6}, {1, 4, 7}, {2, 5, 8} };
        int[][] others = { {1, 2}, {0, 2}, {0, 1} };
        for (int c = 0; c < 3; c++) {
            Board b = play(cols[c][0], others[c][0], cols[c][1], others[c][1], cols[c][2]);
            assertTrue("coluna " + c, b.isGameOver());
            assertEquals("coluna " + c, Ilayout.ID.X, b.getWinner());
        }
    }

    @Test
    public void xWinsOnMainDiagonal() {
        Board b = play(0, 1, 4, 2, 8);
        assertEquals(Ilayout.ID.X, b.getWinner());
    }

    @Test
    public void xWinsOnAntiDiagonal() {
        Board b = play(2, 0, 4, 1, 6);
        assertEquals(Ilayout.ID.X, b.getWinner());
    }

    @Test
    public void winOnTheMiddlePieceIsDetected() {
        // X tem 0 e 2 e fecha a linha jogando no meio (posição 1)
        Board b = play(0, 3, 2, 4, 1);
        assertTrue(b.isGameOver());
        assertEquals(Ilayout.ID.X, b.getWinner());
    }

    @Test
    public void oCanWinToo() {
        Board b = play(0, 3, 1, 4, 8, 5);
        assertTrue(b.isGameOver());
        assertEquals(Ilayout.ID.O, b.getWinner());
    }

    @Test
    public void gameContinuesWhileThereIsNoLine() {
        Board b = play(0, 1, 2, 4);
        assertFalse(b.isGameOver());
    }

    @Test
    public void fullBoardWithoutLineIsADraw() {
        Board b = play(0, 1, 2, 4, 3, 5, 7, 6, 8);
        assertTrue(b.isGameOver());
        assertEquals(Ilayout.ID.Blank, b.getWinner());
    }

    @Test
    public void winOnTheLastMoveBeatsTheDraw() {
        // a 9.ª jogada de X fecha a diagonal 0-4-8
        Board b = play(0, 1, 2, 3, 5, 4, 7, 6, 8);
        assertTrue(b.isGameOver());
        assertEquals(Ilayout.ID.X, b.getWinner());
    }

    @Test(expected = IllegalStateException.class)
    public void getWinnerBeforeTheEndThrows() {
        new Board().getWinner();
    }

    //children()

    @Test
    public void emptyBoardHasNineChildren() {
        assertEquals(9, new Board().children().size());
    }

    @Test
    public void numberOfChildrenEqualsNumberOfFreeCells() {
        Board b = play(4, 0);
        assertEquals(7, b.children().size());
    }

    @Test
    public void childrenFollowAscendingPositionOrder() {
        Board b = play(4);                                   // posições livres: 0,1,2,3,5,6,7,8
        int[] free = { 0, 1, 2, 3, 5, 6, 7, 8 };
        List<Ilayout> children = b.children();
        assertEquals(free.length, children.size());
        for (int k = 0; k < free.length; k++) {
            Board child = (Board) children.get(k);
            assertFalse("filho " + k, child.isBlank(free[k]));
            assertEquals(Ilayout.ID.X, child.getTurn());     // depois da jogada de O volta a vez de X
            assertEquals(7, child.getAvailableMoves().size());
        }
    }

    @Test
    public void childrenDoNotChangeTheReceiver() {
        Board b = play(4, 0);
        String before = b.toString();
        HashSet<Integer> movesBefore = b.getAvailableMoves();
        Ilayout.ID turnBefore = b.getTurn();

        b.children();

        assertEquals(before, b.toString());
        assertEquals(movesBefore, b.getAvailableMoves());
        assertEquals(turnBefore, b.getTurn());
        assertFalse(b.isGameOver());
    }

    @Test
    public void childrenOfAFinishedGameAreEmpty() {
        Board b = play(0, 3, 1, 4, 2);
        assertTrue(b.children().isEmpty());
    }

    @Test
    public void aChildThatWinsIsTerminal() {
        Board b = play(0, 3, 1, 4);                          // X ganha em 2
        Board child = (Board) b.children().get(0);           // primeira posição livre: 2
        assertFalse(child.isBlank(2));
        assertTrue(child.isGameOver());
        assertEquals(Ilayout.ID.X, child.getWinner());
    }

    //clone, equals, available moves

    @Test
    public void cloneIsIndependentOfTheOriginal() {
        Board b = play(4);
        Board copy = (Board) b.clone();
        copy.move(0);
        assertTrue(b.isBlank(0));
        assertEquals(8, b.getAvailableMoves().size());
        assertEquals(7, copy.getAvailableMoves().size());
    }

    @Test
    public void equalsAndHashCodeDependOnTheCells() {
        Board a = play(0, 1);
        Board b = play(0, 1);
        Board c = play(0, 2);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
        assertNotEquals(a, null);
    }

    @Test
    public void getAvailableMovesReturnsACopy() {
        Board b = new Board();
        b.getAvailableMoves().clear();
        assertEquals(9, b.getAvailableMoves().size());
    }

    @Test
    public void toStringShowsBlanksAndPieces() {
        Board b = play(0, 4);
        String[] lines = b.toString().split("\n");
        assertEquals(3, lines.length);
        assertEquals("X - - ", lines[0]);
        assertEquals("- O - ", lines[1]);
        assertEquals("- - - ", lines[2]);
    }
}