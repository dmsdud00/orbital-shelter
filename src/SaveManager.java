import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * [저장 / 불러오기 (F5)]
 * data/save.csv 에 현재 상태를 한 줄에 한 개체씩 UTF-8로 저장한다.
 * 불러오기는 새 Station에 모두 읽은 뒤 성공했을 때만 반환한다.
 * 한 줄이라도 틀리면 GameException을 던져 기존 게임이 그대로 유지되게 한다.
 */

public class SaveManager {

    public static final Path SAVE_PATH = Paths.get("data", "save.csv");

    // ---------------- 저장 ----------------

    public void save(Station st) throws IOException {

        // 저장할 줄을 만들어서 한꺼번에 쓰기
        List<String> lines = new ArrayList<>();
        lines.add("DAY," + st.getDay());
        lines.add("RESOURCE," + Station.FOOD + "," + st.getResource(Station.FOOD));
        lines.add("RESOURCE," + Station.WATER + "," + st.getResource(Station.WATER));
        lines.add("POLICY," + st.getPolicy().getName());

        // 시설은 FACILITY 줄로 저장. 배치 관계는 SURVIVOR 줄에서만 기록
        for (Facility f : st.getFacilities()) {
            lines.add("FACILITY," + f.getId() + "," + f.getTypeCode());
        }

        /** 생존자는 SURVIVOR 줄로 저장. 
         * 배치 관계는 SURVIVOR 줄의 마지막 칸(시설 번호, 0 = 대기)에 기록 */
        for (People p : st.getSurvivors()) {
            Facility f = st.findFacilityOf(p);
            int facilityId = (f == null) ? 0 : f.getId();               // 0 = 대기 상태
            lines.add("SURVIVOR," + p.getId() + "," + p.getName() + "," + p.getHp() + ","
                    + p.getJob().name() + "," + facilityId);
        }

        // 저장 폴더가 없으면 만들고, UTF-8로 쓰기
        Files.createDirectories(SAVE_PATH.getParent());
        Files.write(SAVE_PATH, lines, StandardCharsets.UTF_8);
    }

    // ---------------- 불러오기 ----------------

    /**
     * @throws java.nio.file.NoSuchFileException 저장 파일이 없을 때 (IOException의 하위 예외)
     * @throws GameException 파일 내용이 손상됐을 때
     */
    public Station load() throws IOException, GameException {
        
        // 저장 파일을 UTF-8로 읽어 한 줄씩 처리
        List<String> lines = Files.readAllLines(SAVE_PATH, StandardCharsets.UTF_8);

        /* 저장 파일을 UTF-8로 읽어 한 줄씩 처리 */
        Station st = Station.createEmpty();
        Map<Integer, Facility> facilityById = new HashMap<>();
        List<String[]> survivorRows = new ArrayList<>();
        List<Integer> survivorLineNos = new ArrayList<>();
        Set<String> resourcesSeen = new HashSet<>();
        boolean hasDay = false;
        boolean hasPolicy = false;

        // 각 줄을 읽어 Station에 반영. 한 줄이라도 틀리면 GameException
        int lineNo = 0;
        for (String raw : lines) {
            lineNo++;
            String line = raw.trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] t = line.split(",", -1);

            // 각 줄 종류별로 처리
            try {
                switch (t[0]) {
                    case "DAY":                         // 진행 후 생존 일수
                        needFields(t, 2, lineNo);
                        st.setDay(parseNonNegative(t[1], lineNo));
                        hasDay = true;
                        break;

                    case "RESOURCE":                    // 식량·식수
                        needFields(t, 3, lineNo);
                        if (!t[1].equals(Station.FOOD) && !t[1].equals(Station.WATER)) {
                            throw broken(lineNo, "알 수 없는 자원 " + t[1]);
                        }
                        st.setResource(t[1], parseNonNegative(t[2], lineNo));
                        resourcesSeen.add(t[1]);
                        break;

                    case "POLICY":                      // 배급 정책
                        needFields(t, 2, lineNo);
                        st.setPolicy(policyOf(t[1], lineNo));
                        hasPolicy = true;
                        break;

                    case "FACILITY":                    // 시설
                        needFields(t, 3, lineNo);
                        int fid = Integer.parseInt(t[1]);
                        if (facilityById.containsKey(fid)) {
                            throw broken(lineNo, "시설 번호 중복 " + fid);
                        }
                        Facility f = facilityOf(fid, t[2], lineNo);
                        facilityById.put(fid, f);
                        st.addLoadedFacility(f);
                        break;

                    case "SURVIVOR":                   // 생존자. 배치 관계는 나중에 연결
                        needFields(t, 6, lineNo);
                        survivorRows.add(t);            // 시설을 다 읽은 뒤 연결
                        survivorLineNos.add(lineNo);
                        break;

                    default:
                        throw broken(lineNo, "알 수 없는 줄 종류 " + t[0]);
                }
            } catch (NumberFormatException e) {
                throw broken(lineNo, "숫자 형식 오류");
            }
        }

        // 필수 줄이 모두 있는지 확인
        if (!hasDay || !hasPolicy || resourcesSeen.size() < 2) {
            throw new GameException("필수 줄(DAY, RESOURCE 2개, POLICY)이 빠져 있습니다.");
        }

        // 생존자 생성과 배치 연결
        Set<Integer> survivorIds = new HashSet<>();
        
        for (int i = 0; i < survivorRows.size(); i++) {
            
            String[] t = survivorRows.get(i);
            int no = survivorLineNos.get(i);
            
            // 생존자 줄: SURVIVOR, id, name, hp, job, facilityId
            try {
                
                int id = Integer.parseInt(t[1]);
                String name = t[2];
                int hp = Integer.parseInt(t[3]);
                int facilityId = Integer.parseInt(t[5]);
                Job job;
                
                // 직업 문자열을 Job enum으로 변환. 알 수 없는 직업이면 GameException
                try {
                    job = Job.valueOf(t[4]);
                } catch (IllegalArgumentException e) {
                    throw broken(no, "알 수 없는 직업 " + t[4]);
                }

                // 생존자 id 중복, 이름 비어 있음, 체력 범위 확인
                if (!survivorIds.add(id)) {
                    throw broken(no, "생존자 번호 중복 " + id);
                }
                if (name.isEmpty()) {
                    throw broken(no, "이름이 비어 있음");
                }
                if (hp < 1 || hp > People.MAX_HP) {
                    throw broken(no, "체력은 1~100이어야 함");
                }

                // 생존자 생성 후 Station에 추가
                People p = new People(id, name, hp, job);
                st.addLoadedPeople(p);

                // facilityId가 0이면 대기 상태, 아니면 해당 시설에 배치
                if (facilityId != 0) {
                    Facility f = facilityById.get(facilityId);
                    if (f == null) {
                        throw broken(no, "없는 시설 번호 " + facilityId);
                    }
                    f.addWorker(p);                     // 정원 초과면 GameException
                }
            } catch (NumberFormatException e) {
                throw broken(no, "숫자 형식 오류");
            }
        }
        return st;
    }

    // ---------------- 도우미 ----------------

    private static void needFields(String[] t, int count, int lineNo) throws GameException {
        if (t.length != count) {
            throw broken(lineNo, "칸 수가 " + count + "개여야 함");
        }
    }

    private static int parseNonNegative(String s, int lineNo) throws GameException {
        int v = Integer.parseInt(s.trim());
        if (v < 0) {
            throw broken(lineNo, "음수 값");
        }
        return v;
    }

    private static RationPolicy policyOf(String name, int lineNo) throws GameException {
        if (name.equals("EvenRation")) {
            return new EvenRation();
        }
        throw broken(lineNo, "알 수 없는 배급 정책 " + name);
    }

    private static Facility facilityOf(int id, String code, int lineNo) throws GameException {
        switch (code) {
            case "FARM":
                return new Farm(id);
            case "PURIFIER":
                return new WaterPurifier(id);
            default:
                throw broken(lineNo, "알 수 없는 시설 종류 " + code);
        }
    }

    private static GameException broken(int lineNo, String why) {
        return new GameException(lineNo + "번째 줄: " + why);
    }
}