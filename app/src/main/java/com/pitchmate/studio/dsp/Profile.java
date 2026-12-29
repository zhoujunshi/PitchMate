package com.pitchmate.studio.dsp;

public enum Profile {
    VOCAL("人声", 36, 84, 60, 35,
            "用轻声哼鸣找准起音，再用同样的音高唱出元音。",
            "先放轻音量，用“嗯”从稍低处滑向目标，别用力挤高音。",
            "先听清目标音，轻轻向上滑到位，再保持平稳的气流。",
            "用一个元音轻唱四拍，让气息均匀，注意句尾别往下掉。"),
    GUITAR("吉他", 40, 88, 40, 15,
            "一次只拨一根弦，止住其他弦的共振，等起音过后再看音准。",
            "放松按弦力度，避免把弦向侧面推。空弦也偏高时再微调弦钮。",
            "先检查空弦调音，再靠近品丝按弦，重新拨响单音。",
            "固定按弦位置和拨弦力度，先不加揉弦，让余音自然延长。"),
    VIOLIN("小提琴", 55, 96, 69, 15,
            "用慢长弓拉一个不揉弦的音，先听清音头，再稳定音高。",
            "按弦指向弦枕方向微移，保持弓压不变，再听一次。",
            "按弦指向琴桥方向微移，用相同的弓速复查。",
            "先停下揉弦，稳住手型，试着让整弓的速度和压力一致。"),
    FLUTE("长笛", 60, 96, 72, 15,
            "以中等力度吹长音，保持口形放松，留意音头和尾音。",
            "试着让气流略向下，放松嘴唇，避免气流过急。",
            "维持气息支撑，略微抬高气流角度，慢慢接近目标。",
            "固定吹口角度，用均匀气流延长单音，再逐步加入强弱变化。");

    public final String label, warmup, high, low, steady;
    public final int bottom, top, initial, tolerance;

    Profile(String label, int bottom, int top, int initial, int tolerance,
            String warmup, String high, String low, String steady) {
        this.label = label;
        this.bottom = bottom;
        this.top = top;
        this.initial = initial;
        this.tolerance = tolerance;
        this.warmup = warmup;
        this.high = high;
        this.low = low;
        this.steady = steady;
    }
}
