package com.myweb.matchingsystem.config;

import com.alibaba.fastjson.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.concurrent.atomic.AtomicReference;

@Component
public class MatchingStrategyConfig {

    private static final String GAME_INFO_URL = "http://127.0.0.1:3000/api/user/account/game/info/";

    private final AtomicReference<StrategyParams> paramsRef = new AtomicReference<>(new StrategyParams());

    @Autowired
    private RestTemplate restTemplate;

    public static class StrategyParams {
        private int newbieGamesThreshold = 10;
        private int bronzeRankMax = 1000;
        private int silverRankMax = 2000;
        private int goldRankMax = 3000;
        private int crossRankWaitMultiplier = 2;
        private int baseRatingTolerance = 50;
        private int ratingTolerancePerSecond = 10;

        public int getNewbieGamesThreshold() {
            return newbieGamesThreshold;
        }

        public int getBronzeRankMax() {
            return bronzeRankMax;
        }

        public int getSilverRankMax() {
            return silverRankMax;
        }

        public int getGoldRankMax() {
            return goldRankMax;
        }

        public int getCrossRankWaitMultiplier() {
            return crossRankWaitMultiplier;
        }

        public int getBaseRatingTolerance() {
            return baseRatingTolerance;
        }

        public int getRatingTolerancePerSecond() {
            return ratingTolerancePerSecond;
        }
    }

    @Scheduled(fixedRate = 30000)
    public void refreshConfig() {
        try {
            String response = restTemplate.postForObject(GAME_INFO_URL, null, String.class);
            if (response != null) {
                JSONObject json = JSONObject.parseObject(response);
                StrategyParams newParams = new StrategyParams();
                if (json.containsKey("newbieGamesThreshold")) {
                    newParams.newbieGamesThreshold = json.getIntValue("newbieGamesThreshold");
                }
                if (json.containsKey("bronzeRankMax")) {
                    newParams.bronzeRankMax = json.getIntValue("bronzeRankMax");
                }
                if (json.containsKey("silverRankMax")) {
                    newParams.silverRankMax = json.getIntValue("silverRankMax");
                }
                if (json.containsKey("goldRankMax")) {
                    newParams.goldRankMax = json.getIntValue("goldRankMax");
                }
                if (json.containsKey("crossRankWaitMultiplier")) {
                    newParams.crossRankWaitMultiplier = json.getIntValue("crossRankWaitMultiplier");
                }
                if (json.containsKey("baseRatingTolerance")) {
                    newParams.baseRatingTolerance = json.getIntValue("baseRatingTolerance");
                }
                if (json.containsKey("ratingTolerancePerSecond")) {
                    newParams.ratingTolerancePerSecond = json.getIntValue("ratingTolerancePerSecond");
                }
                paramsRef.set(newParams);
            }
        } catch (Exception e) {
            // 忽略刷新失败，使用旧配置
        }
    }

    public StrategyParams getParams() {
        return paramsRef.get();
    }

    public int getRankLevel(int rating) {
        StrategyParams params = getParams();
        if (rating <= params.bronzeRankMax) {
            return 1;
        } else if (rating <= params.silverRankMax) {
            return 2;
        } else if (rating <= params.goldRankMax) {
            return 3;
        }
        return 4;
    }
}
