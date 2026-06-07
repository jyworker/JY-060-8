package com.myweb.matchingsystem.service.impl.utils;

import com.myweb.matchingsystem.config.MatchingStrategyConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

@Component
public class MatchingPool extends Thread{

    private ReentrantLock lock = new ReentrantLock();
    private List<Player> players = new ArrayList<>();

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private MatchingStrategyConfig strategyConfig;

    private static final String startGameUrl = "http://127.0.0.1:4000/api/pkmatch/start/game/";

    @PostConstruct
    public void init() {
        this.start();
    }

    public void addPlayer(Integer userId, Integer rating, String difficulty, Integer gamesPlayed) {
        lock.lock();
        try {
            Integer rank = strategyConfig.getRankLevel(rating);
            players.add(new Player(userId, rating, 0, difficulty, rank, gamesPlayed));
        } finally {
            lock.unlock();
        }
    }

    public void removePlayer(Integer userId) {
        lock.lock();
        try {
            List<Player> newPlayers = new ArrayList<>();
            for (Player player : players) {
                if (!player.getUserId().equals(userId)) {
                    newPlayers.add(player);
                }
            }
            players = newPlayers;
        } finally {
            lock.unlock();
        }
    }

    private void increaseWaitingTime() {
        for (Player player : players) {
            player.setWaitingTime(player.getWaitingTime() + 1);
        }
    }

    private boolean isNewbie(Player player) {
        MatchingStrategyConfig.StrategyParams params = strategyConfig.getParams();
        return player.getGamesPlayed() < params.getNewbieGamesThreshold();
    }

    private int getRankDiff(Player a, Player b) {
        return Math.abs(a.getRank() - b.getRank());
    }

    private int getAllowedRatingDiff(Player a, Player b) {
        MatchingStrategyConfig.StrategyParams params = strategyConfig.getParams();
        int rankDiff = getRankDiff(a, b);
        int waitMultiplier = (rankDiff > 0) ? params.getCrossRankWaitMultiplier() : 1;
        int minWaitingTime = Math.min(a.getWaitingTime(), b.getWaitingTime());
        return params.getBaseRatingTolerance() + minWaitingTime * params.getRatingTolerancePerSecond() * waitMultiplier;
    }

    private boolean checkMatch(Player a, Player b) {
        if (!a.getDifficulty().equals(b.getDifficulty())) {
            return false;
        }

        boolean aIsNewbie = isNewbie(a);
        boolean bIsNewbie = isNewbie(b);
        if (aIsNewbie != bIsNewbie) {
            return false;
        }

        int ratingDiff = Math.abs(a.getRating() - b.getRating());
        int allowedRatingDiff = getAllowedRatingDiff(a, b);

        if (aIsNewbie && bIsNewbie) {
            return ratingDiff <= allowedRatingDiff;
        }

        int rankDiff = getRankDiff(a, b);
        if (rankDiff == 0) {
            return ratingDiff <= allowedRatingDiff;
        }

        if (rankDiff == 1) {
            return ratingDiff <= allowedRatingDiff;
        }

        return false;
    }

    private void sendResult(Player a, Player b) {
        MultiValueMap<String, String> data = new LinkedMultiValueMap<>();
        data.add("a_id", a.getUserId().toString());
        data.add("b_id", b.getUserId().toString());
        data.add("difficulty", a.getDifficulty());
        restTemplate.postForEntity(startGameUrl, data, String.class);
    }

    private void matchPlayers() {
        boolean[] used = new boolean[players.size()];
        for (int i = 0; i < players.size(); i ++ ) {
            if (used[i]) continue;
            for (int j = i + 1; j < players.size(); j ++ ) {
                if (used[j]) continue;
                Player a = players.get(i);
                Player b = players.get(j);
                if (a.getUserId().equals(b.getUserId())) {
                    used[j] = true;
                    continue;
                }
                if (checkMatch(a, b)) {
                    used[i] = true;
                    used[j] = true;
                    sendResult(a, b);
                    break;
                }
            }
        }
        List<Player> newPlayers = new ArrayList<>();
        for(int i = 0; i < players.size(); i ++ ) {
            if(!used[i]) {
                newPlayers.add(players.get(i));
            }
        }
        players = newPlayers;
    }

    @Override
    public void run() {
        while(true) {
            try {
                Thread.sleep(1000);
                lock.lock();
                try {
                    increaseWaitingTime();
                    matchPlayers();
                } finally {
                    lock.unlock();
                }

            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
    }
}
