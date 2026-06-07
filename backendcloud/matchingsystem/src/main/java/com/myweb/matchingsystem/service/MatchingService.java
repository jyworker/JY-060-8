package com.myweb.matchingsystem.service;

public interface MatchingService {
    String addPlayer(Integer userId, Integer rating, String difficulty, Integer gamesPlayed);
    String removePlayer(Integer userId);
}
