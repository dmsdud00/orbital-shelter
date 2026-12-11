import java.util.Map;

/** [농장]
 * 식량을 생산한다. 
 */

public class Farm extends Facility {

    /** 농장 생성 - 농장 아이디
     * @param id 농장 아이디 */
    public Farm(int id) {
        super(id);
    }

    /** 오늘 FOOD 생산량을 resources에 추가 */
    @Override
    public void produce(Map<String, Integer> resources) {
        resources.merge(Station.FOOD, expectedOutput(), Integer::sum);
    }

    /** 전문 직업 생산량 */
    @Override
    public Job getSpecialist() {
        return Job.FARMER;
    }

    /** 체력 100인 작업자 1명의 하루 생산량 */
    @Override
    public int getBaseOutput() {
        return 9;
    }

    /** 시설 타입 이름 (화면 표시용) */
    @Override
    public String getTypeName() {
        return "농장";
    }

    /** 시설 타입 코드 (저장용) */
    @Override
    public String getTypeCode() {
        return "FARM";
    }
}