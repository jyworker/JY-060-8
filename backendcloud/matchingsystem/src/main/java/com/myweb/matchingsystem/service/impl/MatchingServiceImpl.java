package com.myweb.matchingsystem.service.impl;

import com.myweb.matchingsystem.service.MatchingService;
import com.myweb.matchingsystem.service.impl.utils.MatchingPool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class MatchingServiceImpl implements MatchingService {

    @Autowired
    private MatchingPool matchingPool;

    @Override
    public String addPlayer(Integer userId, Integer rating, String difficulty, Integer gamesPlayed) {
        matchingPool.addPlayer(userId, rating, difficulty, gamesPlayed);
        return "add Player success";
    }

    @Override
    public String removePlayer(Integer userId) {
        matchingPool.removePlayer(userId);
        return "remove Player success";
    }
}
