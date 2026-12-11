/** [균등 배급 정책]
 * 모두 똑같이 식량 3, 식수 5 소비. 충분한 날 체력 +10, 부족한 날 -20 */

public class EvenRation implements RationPolicy {

    /** CSV 저장용 이름 */
    @Override
    public String getName() {
        return "EvenRation";
    }

    /** 화면 표시용 이름 */
    @Override
    public String getLabel() {
        return "균등 배급";
    }

    /** 생존자 s가 하루에 소비하는 자원 양. 
     * resource는 Station.FOOD 또는 Station.WATER */
    @Override
    public int consumption(People s, boolean working, String resource) {
        return resource.equals(Station.FOOD) ? 3 : 5;
    }

    /** 생존자 s의 하루 체력 변화량. 
     * sufficient는 식량·식수가 모두 충분했는지 여부 */
    @Override
    public int hpDelta(People s, boolean working, boolean sufficient) {
        return sufficient ? 10 : -20;
    }
}