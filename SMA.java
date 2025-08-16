package org.example;

import java.io.*;
import java.util.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class SMA {

    static class StockData {
        LocalDate date;
        double adjustedClose;

        StockData(LocalDate date, double adjustedClose) {
            this.date = date;
            this.adjustedClose = adjustedClose;
        }
    }

    static class PerformanceMetrics {
        double averageReturn;
        double volatility;
        double sharpeRatio;
        double maxDrawdown;

        PerformanceMetrics(double averageReturn, double volatility, double sharpeRatio, double maxDrawdown) {
            this.averageReturn = averageReturn;
            this.volatility = volatility;
            this.sharpeRatio = sharpeRatio;
            this.maxDrawdown = maxDrawdown;
        }
    }

    public static void main(String[] args) {
        String filePath = "C:\\Users\\varun\\OneDrive - Indian Institute of Technology Bombay\\Desktop\\Project\\Backtesting\\src\\main\\java\\org\\example\\data.csv";
        double initialCapital = 1_000_000.0;
        double riskFreeRate = 0.02 / 252;

        try {
            List<StockData> stockData = readCSV(filePath);
            int[] windows = {5, 10, 20, 50, 100};
            double bestSharpeRatio = Double.MIN_VALUE;
            int bestWindow = 0;

            for (int window : windows) {
                List<Double> returns = calculateDailyReturns(stockData);
                List<String> signals = generateSignals(stockData, window);
                PerformanceMetrics metrics = analyzeStrategy(stockData, signals, initialCapital, riskFreeRate);

                System.out.printf("Window: %d | Annualized Sharpe Ratio: %.4f | Avg Return: %.4f%% | Volatility: %.4f%%\n",
                        window, metrics.sharpeRatio, metrics.averageReturn * 100, metrics.volatility * 100);


                if (metrics.sharpeRatio > bestSharpeRatio) {
                    bestSharpeRatio = metrics.sharpeRatio;
                    bestWindow = window;
                }
            }

            System.out.println("\nOptimal Moving Average Window: " + bestWindow);
            System.out.printf("Best Annualized Sharpe Ratio: %.4f\n", bestSharpeRatio);

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
        }
    }

    private static List<StockData> readCSV(String filePath) throws IOException {
        List<StockData> data = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        List<String> lines = Files.readAllLines(Paths.get(filePath));

        for (int i = 1; i < lines.size(); i++) {
            String[] parts = lines.get(i).split(",");
            LocalDate date = LocalDate.parse(parts[0], formatter);
            double adjustedClose = Double.parseDouble(parts[5]);
            data.add(new StockData(date, adjustedClose));
        }
        return data;
    }

    private static List<Double> calculateDailyReturns(List<StockData> stockData) {
        List<Double> returns = new ArrayList<>();
        for (int i = 1; i < stockData.size(); i++) {
            double prevClose = stockData.get(i - 1).adjustedClose;
            double currClose = stockData.get(i).adjustedClose;
            returns.add((currClose - prevClose) / prevClose);
        }
        return returns;
    }

    private static List<String> generateSignals(List<StockData> stockData, int window) {
        List<String> signals = new ArrayList<>();
        for (int i = 0; i < stockData.size(); i++) {
            if (i < window) {
                signals.add("HOLD");
                continue;
            }
            double sum = 0.0;
            for (int j = i - window; j < i; j++) {
                sum += stockData.get(j).adjustedClose;
            }
            double movingAverage = sum / window;
            double currClose = stockData.get(i).adjustedClose;
            if (currClose > movingAverage) {
                signals.add("BUY");
            } else {
                signals.add("SELL");
            }
        }
        return signals;
    }

    private static PerformanceMetrics analyzeStrategy(List<StockData> stockData, List<String> signals, double initialCapital, double riskFreeRate) {
        double capital = initialCapital;
        double shares = 0.0;
        double peak = initialCapital;
        double maxDrawdown = 0.0;

        List<Double> portfolioValues = new ArrayList<>();
        List<Double> dailyReturns = new ArrayList<>();

        for (int i = 0; i < signals.size(); i++) {
            double price = stockData.get(i).adjustedClose;

            switch (signals.get(i)) {
                case "BUY":
                    if (capital > 0) {
                        shares = capital / price;
                        capital = 0;
                    }
                    break;
                case "SELL":
                    if (shares > 0) {
                        capital = shares * price;
                        shares = 0;
                    }
                    break;
            }

            double portfolioValue = capital + (shares * price);
            portfolioValues.add(portfolioValue);

            if (i > 0) {
                double prevValue = portfolioValues.get(i - 1);
                dailyReturns.add((portfolioValue - prevValue) / prevValue);
            }

            peak = Math.max(peak, portfolioValue);
            maxDrawdown = Math.max(maxDrawdown, (peak - portfolioValue) / peak);
        }

        double averageDailyReturn = dailyReturns.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double volatilityDaily = calculateVolatilityFromReturns(dailyReturns);

        int tradingDays = 252;
        double annualizedAverageReturn = averageDailyReturn * tradingDays;
        double annualizedVolatility = volatilityDaily * Math.sqrt(tradingDays);
        double annualizedSharpeRatio = (annualizedAverageReturn - riskFreeRate * tradingDays) / annualizedVolatility;

        System.out.printf("Annualized Average Return: %.4f | Annualized Volatility: %.4f | Annualized Sharpe Ratio: %.4f | Max Drawdown: %.4f\n",
                annualizedAverageReturn, annualizedVolatility, annualizedSharpeRatio, maxDrawdown);

        return new PerformanceMetrics(annualizedAverageReturn, annualizedVolatility, annualizedSharpeRatio, maxDrawdown);
    }

    private static double calculateVolatilityFromReturns(List<Double> dailyReturns) {
        double sum = 0.0;
        double squaredSum = 0.0;
        int n = dailyReturns.size();

        for (double dailyReturn : dailyReturns) {
            sum += dailyReturn;
            squaredSum += dailyReturn * dailyReturn;
        }

        double mean = sum / n;
        return Math.sqrt((squaredSum / n) - (mean * mean));
    }
}
