import java.util.Map;

/** [정수기]
 * 식수를 생산한다. 
 */
public class WaterPurifier extends Facility {

    public WaterPurifier(int id) {
        super(id);
    }   /** 오늘 WATER 생산량을 resources에 더한다. */

    @Override
    public void produce(Map<String, Integer> resources) {
        resources.merge(Station.WATER, expectedOutput(), Integer::sum);
    }   /** 시설 타입 이름 (화면 표시용) */

    @Override
    public String getTypeName() {
        return "정수기";
    }   /** 시설 타입 코드 (저장용) */

    @Override
    public String getTypeCode() {
        return "PURIFIER";
    }   /** 시설 타입 코드 (저장용) */
}