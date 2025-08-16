import yfinance as yf
import pandas as pd

def fetchData(tickers):
    start = "2020-01-01"
    end = "2023-12-31"
    all_stocks_data = []
    
    for ticker in tickers:
        try:
            stock_data = yf.download(ticker, start=start, end=end)
            if not stock_data.empty:
                stock_data.columns = ['Open', 'High', 'Low', 'Close', 'Adj Close', 'Volume']
                stock_data = stock_data.reset_index()
                stock_data['Ticker'] = ticker
                all_stocks_data.append(stock_data)
                print(f"Successfully downloaded data for {ticker}")
                
            else:
                print(f"No data available for {ticker}")
        
        except Exception as e:
            print(f"Error downloading data for {ticker}: {e}")
    
    if all_stocks_data:
        all_data = pd.concat(all_stocks_data, ignore_index=True)
        
        output_file = 'data.csv'
        all_data.to_csv(output_file, index=False)
        print(f"\nStock data saved to {output_file}")        
        return all_data
    else:
        print("No stock data was downloaded.")
        return None

tickers = [
    "MSFT", "AAPL", "GOOGL", "AMZN", "NVDA", 
    "META", "TSLA", "JPM", "V", "UNH", 
    "MA", "AVGO", "ADBE", "CRM", "NFLX", 
    "INTC", "CSCO", "PYPL", "ORCL", "ASML"
]

fetchData(tickers)