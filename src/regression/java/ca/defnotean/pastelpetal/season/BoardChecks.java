package ca.defnotean.pastelpetal.season;

import java.util.Random;

/** Plausible mistakes, waits and hints must always leave a solvable six-square game. */
public final class BoardChecks {
    public static void run() {
        int tested=0;
        for(Festival festival:Festival.ALL) {
            assert Festival.at(festival.ordinal()*4L)==festival;
            assert Festival.at(festival.ordinal()*4L+35)==festival;
            for(int i=0;i<1250;i++) {
                var rng=new Random(837456L*i+festival.ordinal());
                var game=new Board(festival,rng);
                assert !game.won();
                assert game.press(-1)==Board.Result.WAIT && game.press(6)==Board.Result.WAIT;
                for(int j=0;j<i%19 && !game.won();j++) {
                    for(int k=0,n=rng.nextInt(75);k<n;k++)game.tick();
                    if(rng.nextInt(5)==0)game.hint();
                    game.press(rng.nextInt(6));
                }
                for(int j=0;j<1000 && !game.won();j++) {
                    int tone=game.tick();
                    assert tone>=-1 && tone<6;
                    int solution=game.solution();
                    if(solution<0)continue;
                    assert solution<6;
                    if(i%41==0) {
                        for(int k=0;k<6;k++)assert Board.Tile.read(game.tile(k).pack()).equals(game.tile(k));
                        assert !game.prompt().isBlank();
                        int suggestion=game.hint();
                        if(suggestion>=0)assert suggestion==solution;
                    }
                    var outcome=game.press(solution);
                    assert outcome==Board.Result.HIT || outcome==Board.Result.WIN:festival+" / "+i;
                }
                assert game.won():festival+" seed "+i;
                assert game.solution()==-1 && game.press(1)==Board.Result.WAIT;
                assert game.prompt().equals("All done!");
                tested++;
            }
        }
        System.out.println(tested+" festival boards solved after randomized inputs.");
    }
}
