package com.todaypower.widget;

/** 各省居民“一户一表”阶梯电价参考表（按月用电量分档，单位：元/度、度/月）。 */
public final class Tariff {
    private Tariff() {}

    public static final String[] PROVINCES = {
            "北京", "天津", "河北", "山西", "内蒙古", "辽宁", "吉林", "黑龙江",
            "上海", "江苏", "浙江", "安徽", "福建", "江西", "山东", "河南",
            "湖北", "湖南", "广东", "广西", "海南", "重庆", "四川", "贵州",
            "云南", "西藏", "陕西", "甘肃", "青海", "宁夏", "新疆"
    };

    // {一档价, 二档价, 三档价, 一档上限(度/月), 二档上限(度/月)}
    private static final double[][] DATA = {
            {0.4883, 0.5383, 0.7883, 240, 400},
            {0.4900, 0.5400, 0.7900, 220, 400},
            {0.5200, 0.5700, 0.8200, 180, 280},
            {0.4770, 0.5270, 0.7770, 170, 260},
            {0.4150, 0.4650, 0.7150, 170, 260},
            {0.5000, 0.5500, 0.8000, 180, 280},
            {0.5250, 0.5750, 0.8250, 170, 260},
            {0.5100, 0.5600, 0.8100, 170, 260},
            {0.6170, 0.6670, 0.9170, 240, 400},
            {0.5283, 0.5783, 0.8283, 230, 400},
            {0.5380, 0.5880, 0.8380, 230, 400},
            {0.5653, 0.6153, 0.8653, 180, 350},
            {0.4983, 0.5483, 0.7983, 200, 400},
            {0.6000, 0.6500, 0.9000, 180, 350},
            {0.5469, 0.5969, 0.8469, 210, 400},
            {0.5600, 0.6100, 0.8600, 180, 260},
            {0.5730, 0.6230, 0.8730, 200, 400},
            {0.5880, 0.6380, 0.8880, 180, 400},
            {0.5900, 0.6400, 0.8900, 260, 600},
            {0.5283, 0.5783, 0.8283, 230, 400},
            {0.6083, 0.6583, 0.9083, 220, 360},
            {0.5200, 0.5700, 0.8200, 200, 400},
            {0.5224, 0.6224, 0.8224, 180, 280},
            {0.4556, 0.5056, 0.7556, 180, 260},
            {0.4230, 0.4730, 0.7230, 170, 260},
            {0.4900, 0.5400, 0.7900, 150, 250},
            {0.4983, 0.5483, 0.7983, 180, 350},
            {0.5100, 0.5600, 0.8100, 160, 260},
            {0.3771, 0.4271, 0.6771, 150, 250},
            {0.4486, 0.4986, 0.7486, 170, 260},
            {0.3900, 0.4400, 0.6900, 170, 260}
    };

    private static final String CITIES =
            "长沙,株洲,湘潭,衡阳,邵阳,岳阳,常德,张家界,益阳,郴州,永州,怀化,娄底,湘西>湖南;"
            + "广州,深圳,珠海,汕头,佛山,韶关,湛江,肇庆,江门,茂名,惠州,梅州,汕尾,河源,阳江,清远,东莞,中山,潮州,揭阳,云浮>广东;"
            + "杭州,宁波,温州,嘉兴,湖州,绍兴,金华,衢州,舟山,台州,丽水>浙江;"
            + "南京,无锡,徐州,常州,苏州,南通,连云港,淮安,盐城,扬州,镇江,泰州,宿迁>江苏;"
            + "成都,绵阳,德阳,泸州,宜宾,南充,乐山,自贡,攀枝花>四川;"
            + "武汉,宜昌,襄阳,荆州,黄冈,十堰,孝感>湖北;"
            + "济南,青岛,烟台,潍坊,临沂,淄博,济宁>山东;"
            + "郑州,洛阳,开封,新乡,南阳,安阳>河南;"
            + "合肥,芜湖,蚌埠,安庆,阜阳,马鞍山>安徽;"
            + "福州,厦门,泉州,漳州,莆田,宁德>福建;"
            + "南昌,赣州,九江,上饶,宜春>江西;"
            + "沈阳,大连,鞍山,抚顺>辽宁;长春,吉林市>吉林;哈尔滨,大庆,齐齐哈尔>黑龙江;"
            + "石家庄,唐山,保定,邯郸,廊坊>河北;太原,大同,运城>山西;呼和浩特,包头,鄂尔多斯>内蒙古;"
            + "西安,咸阳,宝鸡,榆林>陕西;兰州,天水>甘肃;西宁>青海;银川>宁夏;乌鲁木齐,克拉玛依>新疆;"
            + "南宁,桂林,柳州,北海>广西;海口,三亚>海南;贵阳,遵义>贵州;昆明,大理,曲靖>云南;拉萨>西藏";

    public static int indexOf(String name) {
        if (name == null) return -1;
        for (int i = 0; i < PROVINCES.length; i++) {
            if (PROVINCES[i].equals(name)) return i;
        }
        return -1;
    }

    /** 根据地址文字（电表位置等）推断省份下标，推断不出返回 -1。 */
    public static int inferFromText(String text) {
        if (text == null || text.isEmpty()) return -1;
        for (int i = 0; i < PROVINCES.length; i++) {
            if (text.contains(PROVINCES[i])) return i;
        }
        String[] groups = CITIES.split(";");
        for (String g : groups) {
            String[] p = g.split(">");
            if (p.length != 2) continue;
            String prov = p[1];
            int idx = indexOf(prov);
            if (idx < 0) continue;
            for (String city : p[0].split(",")) {
                if (!city.isEmpty() && text.contains(city)) return idx;
            }
        }
        return -1;
    }

    /** 从地址文字里找出城市名，找不到返回 ""。 */
    public static String inferCity(String text) {
        if (text == null || text.isEmpty()) return "";
        String[] groups = CITIES.split(";");
        for (String g : groups) {
            String[] p = g.split(">");
            if (p.length != 2) continue;
            for (String city : p[0].split(",")) {
                if (!city.isEmpty() && text.contains(city)) return city;
            }
        }
        return "";
    }

    public static double tierPrice(int prov, int tier) {
        if (prov < 0 || prov >= DATA.length) prov = 17;
        return DATA[prov][Math.max(0, Math.min(2, tier - 1))];
    }

    /** 当月用电量落在第几档：1、2、3。 */
    public static int tier(int prov, double monthKwh) {
        if (prov < 0 || prov >= DATA.length) prov = 17;
        double[] d = DATA[prov];
        if (monthKwh <= d[3]) return 1;
        if (monthKwh <= d[4]) return 2;
        return 3;
    }

    /** 当月用电量所处档位的单价（元/度）。 */
    public static double priceFor(int prov, double monthKwh) {
        return tierPrice(prov, tier(prov, monthKwh));
    }

    /** 按阶梯价计算某月用电量对应的总电费（元）。 */
    public static double cost(int prov, double monthKwh) {
        if (prov < 0 || prov >= DATA.length) prov = 17;
        if (monthKwh <= 0) return 0;
        double[] d = DATA[prov];
        double t1 = d[3], t2 = d[4];
        double kwh = monthKwh;
        double cost = 0;
        double in1 = Math.min(kwh, t1);
        cost += in1 * d[0];
        if (kwh > t1) {
            double in2 = Math.min(kwh, t2) - t1;
            cost += in2 * d[1];
        }
        if (kwh > t2) cost += (kwh - t2) * d[2];
        return cost;
    }

    public static double tierLimit(int prov, int tier) {
        if (prov < 0 || prov >= DATA.length) prov = 17;
        return tier == 1 ? DATA[prov][3] : DATA[prov][4];
    }

    public static String tierName(int tier) {
        return tier == 1 ? "一档" : tier == 2 ? "二档" : "三档";
    }
}
