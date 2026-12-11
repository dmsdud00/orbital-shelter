import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * [하루 진행 결과]
 * Station이 만들어 반환하고, 화면(Main)이 받아서 출력한다.
 * 로직이 직접 출력하지 않게 해서, 나중에 Swing 화면에서도 같은 결과를 쓸 수 있다.
 */

public class DayReport {

    private final int day;
    private final Map<String, Integer> produced = new HashMap<>();
    private final Map<String, Integer> consumed = new HashMap<>();
    private final List<String> shortages = new ArrayList<>();
    private final List<String> deaths = new ArrayList<>();
    private boolean gameOver;   // 패배: 생존자 전원 사망
    private boolean victory;    // 승리: 30일 생존

    /** @param day 이 보고서가 다루는 날 (진행 후의 생존 일수) */
    public DayReport(int day) {
        this.day = day;
    }

    // ---- Station이 기록할 때 쓰는 메서드 (같은 패키지에서만) ----

    
    void addProduced(String resource, int amount) {
        produced.merge(resource, amount, Integer::sum);
    } /** 생산된 자원을 기록한다.
     * @param resource 자원 이름
     * @param amount 생산량
     */

    
    void addConsumed(String resource, int amount) {
        consumed.merge(resource, amount, Integer::sum);
    } /** 소모된 자원을 기록한다.
     * @param resource 자원 이름
     * @param amount 소모량
     */

   
    void addShortage(String resource) {
        shortages.add(resource);
    } /** 부족한 자원을 기록한다.
     * @param resource 자원 이름
     */

    
    void addDeath(String survivorName) {
        deaths.add(survivorName);
    } /** 사망한 생존자를 기록한다.
     * @param survivorName 사망한 생존자 이름
     */

    void setGameOver(boolean gameOver) {
        this.gameOver = gameOver;
    } // 게임 패배 여부를 기록한다. (생존자 전원 사망)

    void setVictory(boolean victory) {
        this.victory = victory;
    } // 게임 승리 여부를 기록한다. (30일 생존)

    // ---- 화면이 읽을 때 쓰는 메서드 ----

    public int getDay() {
        return day;
    }   // dayReport가 다루는 날 (진행 후의 생존 일수)

    public int getProduced(String resource) {
        return produced.getOrDefault(resource, 0);
    }   // dayReport가 다루는 날에 생산된 자원량

    public int getConsumed(String resource) {
        return consumed.getOrDefault(resource, 0);
    }   // dayReport가 다루는 날에 소비된 자원량

    public List<String> getShortages() {
        return Collections.unmodifiableList(shortages);
    }   // dayReport가 다루는 날에 부족했던 자원 목록

    public boolean hasShortage() {
        return !shortages.isEmpty();
    }   // dayReport가 다루는 날에 부족한 자원이 있었는지

    public List<String> getDeaths() {
        return Collections.unmodifiableList(deaths);
    }   // dayReport가 다루는 날에 사망한 생존자 목록

    public boolean isGameOver() {
        return gameOver;
    }   // dayReport가 다루는 날에 게임이 끝났는지 (패배: 생존자 전원 사망)

    public boolean isVictory() {
        return victory;
    }   // dayReport가 다루는 날에 게임이 끝났는지 (승리: 30일 생존)
}