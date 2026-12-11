import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * [Swing 텍스트 게임 화면]
 * 콘솔 화면과 같은 구성: 제목 / 상태줄 / 메뉴 버튼(탭) / 안내 칸 / 선택 칸 / 결과 창.
 * 창은 하나이고 텍스트만 바뀐다. 게임 규칙은 모두 Station에 있다.
 * 시간: DAY_SECONDS초마다 하루가 자동으로 지나간다 (Swing Timer).
 *       선택 칸에 입력하는 중과 일시정지 중에는 시간이 멈춘다.
 * 실행: java -jar OrbitalShelter.jar  또는  java -cp bin SwingMain
 */
public class SwingMain extends JFrame {

    private static final Font BASE = new Font(Font.DIALOG, Font.PLAIN, 15);

    /** 하루의 길이 (초). 이 시간이 지나면 자동으로 다음 날이 된다 */
    public static final int DAY_SECONDS = 20;

    private Station station = new Station();
    private final SaveManager saveManager = new SaveManager();

    private final JLabel statusLabel = new JLabel();
    private final JLabel timeLabel = new JLabel();       // 다음 날까지 남은 시간
    private final JButton pauseButton = new JButton("일시정지");
    private final JLabel guideLabel = new JLabel();       // 안내 칸
    private final JTextField inputField = new JTextField(); // 선택 칸
    private final JButton okButton = new JButton("확인");
    private final JTextArea output = new JTextArea();     // 결과 창

    /** 선택 칸에 입력이 들어오면 실행할 동작. null이면 입력 대기 아님 */
    private Consumer<String> pending;

    /** 1초마다 남은 시간을 줄이고, 0이 되면 하루를 진행하는 타이머 */
    private final Timer clock = new Timer(1000, e -> tick());
    private int secondsLeft = DAY_SECONDS;
    private boolean paused = false;

    public SwingMain() {
        super("30일의 궤도 (Orbital Shelter)");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(980, 650);
        setLocationRelativeTo(null);

        // ---- 위: 제목 / 상태줄 / 메뉴 탭 ----
        JLabel title = new JLabel("30일의 궤도 (Orbital Shelter)");
        title.setFont(new Font(Font.DIALOG, Font.BOLD, 22));
        JLabel subtitle = new JLabel("지구 궤도의 작은 대피소에서 " + Station.GOAL_DAYS + "일을 버티세요.");
        subtitle.setFont(BASE);
        statusLabel.setFont(new Font(Font.DIALOG, Font.BOLD, 15));
        timeLabel.setFont(BASE);
        pauseButton.setFont(new Font(Font.DIALOG, Font.PLAIN, 13));
        pauseButton.addActionListener(e -> togglePause());

        JPanel tabs = new JPanel(new GridLayout(1, 8, 4, 4));
        tabs.add(tab("1. 생존자 관리", this::survivorMenu));
        tabs.add(tab("2. 시설 관리", this::facilityMenu));
        tabs.add(tab("3. 다음 날로", this::advanceDay));
        tabs.add(tab("4. 현황 조회", this::showStatus));
        tabs.add(tab("5. 저장", this::save));
        tabs.add(tab("6. 불러오기", this::load));
        tabs.add(tab("0. 종료", this::quit));
        tabs.add(pauseButton);

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setBorder(BorderFactory.createEmptyBorder(12, 14, 6, 14));
        for (JLabel l : new JLabel[]{title, subtitle, statusLabel, timeLabel}) {
            l.setAlignmentX(LEFT_ALIGNMENT);
            top.add(l);
        }
        tabs.setAlignmentX(LEFT_ALIGNMENT);
        tabs.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        top.add(tabs);

        // ---- 가운데: 안내 칸 / 선택 칸 / 결과 창 ----
        guideLabel.setFont(BASE);
        inputField.setFont(BASE);
        inputField.addActionListener(e -> submit());     // Enter
        okButton.addActionListener(e -> submit());

        JPanel inputRow = new JPanel(new BorderLayout(6, 0));
        inputRow.add(new JLabel("선택> "), BorderLayout.WEST);
        inputRow.add(inputField, BorderLayout.CENTER);
        inputRow.add(okButton, BorderLayout.EAST);

        JPanel ask = new JPanel(new GridLayout(2, 1, 0, 6));
        ask.setBorder(BorderFactory.createEmptyBorder(6, 14, 8, 14));
        ask.add(guideLabel);
        ask.add(inputRow);

        output.setEditable(false);
        output.setLineWrap(true);
        output.setFont(BASE);
        output.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        JScrollPane scroll = new JScrollPane(output);
        scroll.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(0, 14, 14, 14),
                BorderFactory.createLineBorder(Color.GRAY)));

        JPanel center = new JPanel(new BorderLayout());
        center.add(ask, BorderLayout.NORTH);
        center.add(scroll, BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);

        showResult("생존자를 영입하고, 시설을 지어 배치하면 자원이 생산됩니다.\n"
                + "생존자 1명은 하루에 식량 3, 식수 5를 소비합니다.\n\n"
                + "[시간] 하루는 " + DAY_SECONDS + "초입니다. 시간이 다 되면 자동으로 다음 날이 됩니다.\n"
                + "       '3. 다음 날로'를 누르면 기다리지 않고 바로 넘어갑니다.\n"
                + "       선택 칸에 입력하는 동안과 '일시정지' 중에는 시간이 멈춥니다.\n\n"
                + "위의 메뉴 버튼을 눌러 시작하세요.");
        idle();
        clock.start();
    }

    // ---------------- 시간 (타이머) ----------------

    private void tick() {
        if (paused || pending != null || station.isFinished()) {
            refreshStatus();                    // 멈춘 이유를 표시만 갱신
            return;
        }
        secondsLeft--;
        if (secondsLeft <= 0) {
            advanceDay();                       // 자동으로 다음 날
        } else {
            refreshStatus();
        }
    }

    private void togglePause() {
        paused = !paused;
        pauseButton.setText(paused ? "재개" : "일시정지");
        refreshStatus();
    }

    // ---------------- 입력 흐름 ----------------

    /** 안내 칸에 질문을 띄우고, 선택 칸 입력을 handler로 넘긴다 */
    private void ask(String guide, Consumer<String> handler) {
        guideLabel.setText(guide);
        pending = handler;
        inputField.setEnabled(true);
        okButton.setEnabled(true);
        inputField.setText("");
        inputField.requestFocusInWindow();
        refreshStatus();
    }

    /** 숫자 질문. 숫자가 아니면 안내 후 같은 질문을 다시 한다 */
    private void askInt(String guide, IntHandler handler) {
        ask(guide, text -> {
            try {
                handler.handle(Integer.parseInt(text.trim()));
            } catch (NumberFormatException e) {
                askInt("[안내] 숫자를 입력하세요. " + guide, handler);
            }
        });
    }

    private interface IntHandler {
        void handle(int value);
    }

    private void submit() {
        if (pending == null) {
            return;
        }
        Consumer<String> handler = pending;
        pending = null;
        String text = inputField.getText();
        inputField.setText("");
        idle();                         // handler가 다음 질문을 하면 다시 열린다
        handler.accept(text);
    }

    /** 입력 대기 없음: 메뉴 버튼을 고르라는 안내 */
    private void idle() {
        if (pending == null) {
            guideLabel.setText("메뉴 버튼을 눌러 선택하세요. 시간이 지나면 자동으로 다음 날이 됩니다.");
            inputField.setEnabled(false);
            okButton.setEnabled(false);
        }
    }

    /** 규칙 위반(GameException)은 안내 칸에 표시 */
    private interface GameAction {
        void execute() throws GameException;
    }

    private void run(GameAction action) {
        try {
            action.execute();
        } catch (GameException e) {
            pending = null;
            idle();
            guideLabel.setText("[안내] " + e.getMessage());
        }
        refreshStatus();
    }

    // ---------------- 메뉴 1: 생존자 관리 ----------------

    private void survivorMenu() {
        showResult("[생존자 관리]  영입 비용: 식량 " + Station.RECRUIT_FOOD + "\n\n" + peopleText());
        askInt("1. 영입   2. 목록   3. 추방   0. 취소", c -> {
            switch (c) {
                case 1:
                    ask("영입할 생존자 이름을 입력하세요.", name -> run(() -> {
                        People p = station.recruit(name);
                        showResult("영입 완료: " + p + " - 대기 중 (식량 -" + Station.RECRUIT_FOOD + ")\n\n"
                                + peopleText());
                    }));
                    break;
                case 2:
                    showResult("[생존자 목록]\n\n" + peopleText());
                    break;
                case 3:
                    askInt("추방할 생존자 번호를 입력하세요.", id -> run(() -> {
                        People p = station.expel(id);
                        showResult("추방했습니다: " + p.getName() + "\n\n" + peopleText());
                    }));
                    break;
                case 0:
                    break;
                default:
                    guideLabel.setText("[안내] 0~3 사이의 번호를 입력하세요.");
            }
        });
    }

    // ---------------- 메뉴 2: 시설 관리 ----------------

    private void facilityMenu() {
        showResult("[시설 관리]  건설 비용: 식량 " + Station.BUILD_FOOD + " + 식수 " + Station.BUILD_WATER
                + " / 시설당 1명 배치\n\n" + facilityText() + "\n" + peopleText());
        askInt("1. 건설   2. 목록   3. 생존자 배치   4. 배치 해제   0. 취소", c -> {
            switch (c) {
                case 1:
                    askInt("건설할 시설: 1. 농장   2. 정수기", type -> run(() -> {
                        Facility f = station.build(type);
                        showResult("건설 완료: " + f + " - 생존자를 배치해야 가동됩니다.\n\n" + facilityText());
                    }));
                    break;
                case 2:
                    showResult("[시설 목록]\n\n" + facilityText());
                    break;
                case 3:
                    askInt("배치할 생존자 번호를 입력하세요.", pid ->
                        askInt("배치할 시설 번호를 입력하세요.", fid -> run(() -> {
                            station.assign(pid, fid);
                            showResult("배치 완료: " + station.findPeople(pid).getName() + " → "
                                    + station.findFacility(fid) + "\n\n" + facilityText() + "\n" + peopleText());
                        })));
                    break;
                case 4:
                    askInt("배치 해제할 생존자 번호를 입력하세요.", pid -> run(() -> {
                        station.unassign(pid);
                        showResult("배치 해제: " + station.findPeople(pid).getName() + " - 대기 중\n\n"
                                + facilityText() + "\n" + peopleText());
                    }));
                    break;
                case 0:
                    break;
                default:
                    guideLabel.setText("[안내] 0~4 사이의 번호를 입력하세요.");
            }
        });
    }

    // ---------------- 메뉴 3: 하루 진행 ----------------

    private void advanceDay() {
        pending = null;
        secondsLeft = DAY_SECONDS;              // 다음 날 시간 다시 시작
        if (station.isFinished()) {
            askNewGame("게임이 이미 끝났습니다.");
            return;
        }
        DayReport r = station.advanceDay();
        StringBuilder sb = new StringBuilder("----- " + r.getDay() + "일차가 지났습니다 (남은 날 "
                + Math.max(0, Station.GOAL_DAYS - r.getDay()) + "일) -----\n\n");
        sb.append("생산: 식량 +").append(r.getProduced(Station.FOOD))
          .append(", 식수 +").append(r.getProduced(Station.WATER)).append("\n");
        sb.append("소비: 식량 -").append(r.getConsumed(Station.FOOD))
          .append(", 식수 -").append(r.getConsumed(Station.WATER))
          .append(" (").append(station.getPolicy().getLabel()).append(")\n\n");
        if (r.hasShortage()) {
            List<String> names = new ArrayList<>();
            for (String key : r.getShortages()) {
                names.add(label(key));
            }
            sb.append("부족: ").append(String.join(", ", names)).append(" → 생존자 전원 체력 감소\n");
        } else {
            sb.append("자원이 충분해 체력이 회복되었습니다.\n");
        }
        if (!r.getDeaths().isEmpty()) {
            sb.append("사망: ").append(String.join(", ", r.getDeaths())).append("\n");
        }
        sb.append("\n").append(peopleText());

        if (r.isGameOver()) {
            sb.append("\n*** 게임 오버: 생존자가 모두 사망했습니다. 생존 일수 ").append(r.getDay()).append("일 ***");
        } else if (r.isVictory()) {
            sb.append("\n*** 승리: ").append(Station.GOAL_DAYS).append("일을 버텼습니다! 생존자 ")
              .append(station.getSurvivors().size()).append("명 ***");
        }
        showResult(sb.toString());

        if (r.isGameOver() || r.isVictory()) {
            askNewGame("게임이 끝났습니다.");
        } else {
            idle();
        }
    }

    private void askNewGame(String message) {
        ask(message + " 새 게임을 시작할까요? (y/n)", answer -> {
            if (answer.trim().equalsIgnoreCase("y")) {
                station = new Station();
                secondsLeft = DAY_SECONDS;
                showResult("새 게임을 시작합니다.\n\n" + peopleText());
            }
        });
    }

    // ---------------- 메뉴 4: 현황 조회 ----------------

    private void showStatus() {
        Map<String, Integer> production = new HashMap<>();
        for (Facility f : station.getFacilities()) {
            if (f.isActive()) {
                f.produce(production);          // 다형성으로 예상 생산량 계산
            }
        }
        StringBuilder sb = new StringBuilder("[현황] " + station.getDay() + "일차 / 목표 " + Station.GOAL_DAYS
                + "일, 정책 " + station.getPolicy().getLabel() + "\n\n");
        for (String key : new String[]{Station.FOOD, Station.WATER}) {
            int need = 0;
            for (People p : station.getSurvivors()) {
                need += station.getPolicy().consumption(p, station.isWorking(p), key);
            }
            sb.append(String.format("%s %3d %s 하루 예상 %+d%n", label(key), station.getResource(key),
                    bar(station.getResource(key)), production.getOrDefault(key, 0) - need));
        }
        sb.append("\n").append(facilityText()).append("\n").append(peopleText());
        showResult(sb.toString());

        if (station.getSurvivors().isEmpty()) {
            pending = null;
            idle();
            return;
        }
        askInt("정렬: 1. 체력 높은 순   2. 체력 낮은 순   3. 이름순   0. 건너뛰기", c -> {
            List<People> sorted = new ArrayList<>(station.getSurvivors());
            switch (c) {
                case 1: sorted.sort(Comparator.comparingInt(People::getHp).reversed()); break;
                case 2: sorted.sort(Comparator.comparingInt(People::getHp)); break;
                case 3: sorted.sort(Comparator.comparing(People::getName)); break;
                case 0: return;
                default:
                    guideLabel.setText("[안내] 0~3 사이의 번호를 입력하세요.");
                    return;
            }
            showResult("[생존자 정렬]\n\n" + peopleText(sorted));
        });
    }

    // ---------------- 메뉴 5·6·0 ----------------

    private void save() {
        pending = null;
        try {
            saveManager.save(station);
            showResult("저장했습니다: " + SaveManager.SAVE_PATH);
        } catch (IOException e) {
            showResult("[오류] 저장에 실패했습니다: " + e.getMessage());
        }
        idle();
    }

    private void load() {
        pending = null;
        try {
            station = saveManager.load();
            secondsLeft = DAY_SECONDS;
            showResult("불러왔습니다: " + station.getDay() + "일차\n\n" + facilityText() + "\n" + peopleText());
        } catch (NoSuchFileException e) {
            showResult("[안내] 저장 파일이 없습니다. 현재 게임을 유지합니다.");
        } catch (IOException e) {
            showResult("[오류] 파일을 읽을 수 없습니다: " + e.getMessage());
        } catch (GameException e) {
            showResult("[오류] 저장 파일이 손상되었습니다(" + e.getMessage() + ").\n현재 게임을 유지합니다.");
        }
        idle();
    }

    private void quit() {
        ask("저장하고 종료할까요? (y: 저장 후 종료, n: 그냥 종료, 다른 입력: 취소)", answer -> {
            String a = answer.trim();
            if (a.equalsIgnoreCase("y")) {
                save();
                clock.stop();
                dispose();
                System.exit(0);
            } else if (a.equalsIgnoreCase("n")) {
                clock.stop();
                dispose();
                System.exit(0);
            }
        });
    }

    // ---------------- 출력 도우미 ----------------

    private void showResult(String text) {
        output.setText(text);
        output.setCaretPosition(0);
        refreshStatus();
    }

    private void refreshStatus() {
        int day = station.getDay();
        statusLabel.setText("=== " + day + "일차 / " + Station.GOAL_DAYS + "일 (남은 날 "
                + Math.max(0, Station.GOAL_DAYS - day) + "일) " + progressBar(day)
                + " | 식량 " + station.getResource(Station.FOOD)
                + " | 식수 " + station.getResource(Station.WATER)
                + " | 생존자 " + station.getSurvivors().size() + "명 ===");

        String time;
        if (station.isFinished()) {
            time = "게임이 끝났습니다.";
        } else if (paused) {
            time = "일시정지 중 - '재개'를 누르면 시간이 다시 흐릅니다.";
        } else if (pending != null) {
            time = "입력 중이라 시간이 멈춰 있습니다. (다음 날까지 " + secondsLeft + "초)";
        } else {
            time = "다음 날까지 " + secondsLeft + "초 " + timeBar();
        }
        timeLabel.setText(time);
    }

    /** 30일 중 지난 날을 10칸 막대로 */
    private static String progressBar(int day) {
        int filled = Math.min(10, day * 10 / Station.GOAL_DAYS);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < 10; i++) {
            sb.append(i < filled ? "#" : "-");
        }
        return sb.append("]").toString();
    }

    /** 오늘 남은 시간을 막대로 (줄어드는 막대) */
    private String timeBar() {
        int filled = secondsLeft * 10 / DAY_SECONDS;
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < 10; i++) {
            sb.append(i < filled ? "#" : "-");
        }
        return sb.append("]").toString();
    }

    private String peopleText() {
        return peopleText(station.getSurvivors());
    }

    private String peopleText(List<People> list) {
        if (list.isEmpty()) {
            return "생존자가 없습니다.\n";
        }
        StringBuilder sb = new StringBuilder("생존자\n");
        for (People p : list) {
            Facility f = station.findFacilityOf(p);
            sb.append("  ").append(p).append(" - ")
              .append(f == null ? "대기" : f.getTypeName() + " " + f.getId() + "번").append("\n");
        }
        return sb.toString();
    }

    private String facilityText() {
        if (station.getFacilities().isEmpty()) {
            return "시설이 없습니다.\n";
        }
        StringBuilder sb = new StringBuilder("시설\n");
        for (Facility f : station.getFacilities()) {
            List<String> names = new ArrayList<>();
            for (People p : f.getWorkers()) {
                names.add(p.getName());
            }
            sb.append("  ").append(f).append(", 작업자: ").append(names.isEmpty() ? "없음" : String.join(", ", names))
              .append(", 예상 생산 ").append(f.expectedOutput()).append("\n");
        }
        return sb.toString();
    }

    private static String label(String key) {
        return key.equals(Station.FOOD) ? "식량" : "식수";
    }

    /** [###-------] 막대: 칸 하나 = 10, 최대 10칸 */
    private static String bar(int amount) {
        int filled = Math.min(10, amount / 10);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < 10; i++) {
            sb.append(i < filled ? "#" : "-");
        }
        return sb.append("]").toString();
    }

    private static JButton tab(String text, Runnable action) {
        JButton b = new JButton(text);
        b.setFont(new Font(Font.DIALOG, Font.PLAIN, 13));
        b.setMargin(new Insets(4, 2, 4, 2));
        b.addActionListener(e -> action.run());
        return b;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SwingMain().setVisible(true));
    }
}