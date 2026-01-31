import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/* appache lib for proxy */
import org.apache.commons.httpclient;
import org.apache.commons.httpclient;
import org.apache.commons.httpclient.methods;

class TimeStamp
{
	int year;
	String month;
	int day;
	int hour;
	int minute;
	int second;

	public TimeStamp(int year, String month, int day, int hour)
	{
		this.year = year;
		this.month = month;
		this.day = day;
		this.hour = hour;
		this.minute = -1;
		this.second = -1;
	}

	/* this is not exact!!! you should fix this at some point */
	public void UTCtoEST()
	{
		hour -= 5;
		if(hour < 0) {
			hour += 24;
		}
	}

	@Override
	public String toString()
	{
		String returnString =  month + " " + day + ", " + year + " hr:" + hour;
		return returnString;
	}
}

class MarketNode
{
	public TimeStamp date;
	public float price;
	public int amountSold;

	public MarketNode(TimeStamp date, float price, int amountSold)
	{
		this.date = date;
		this.price = price;
		this.amountSold = amountSold;
	}

	@Override
	public String toString()
	{
		return date + "[$" + price + "]"  + "[" + amountSold + " sold]";
	}
}

class Listing
{
	/* print out flags */
	static final String BOLD = "\u001B[1m";
	static final String RESET = "\u001B[0m";

	public String name;
	/* The price is the lowest BIN option! */
	public float price;
	public String url;
	public int quantity;
	public String marketId;
	public List<MarketNode> marketData;
	/* Update the time stamp when data is changed to log last data change */
	public String updatedTimeStamp;

	public Listing(String name, float price, String url, int quantity)
	{
		this.name = name;
		this.price = price;
		this.url = url;
		this.quantity = quantity;
		this.marketId = marketId = "Undefined";
		this.marketData = new ArrayList<>();
	}

	public void SetMarketData(List<MarketNode> md)
	{
		marketData = md;
	}

	@Override
	public String toString(){
		return name
			+ BOLD + "\n\t[$" + String.valueOf(price) + RESET
			+ "]\n\tQTY:" + quantity 
			+ "m_id:" + marketId
			+ "\n\tURL:" + url;
	}
}

public class steamtrade
{
	/* PROXY */
	public static String proxyIP;
	public static String proxyPort;

	public static String proxyUsername;
	public static String proxyPassword;

	/* argument listings */
	public static boolean blockGetRequest = false;
	/* argument shows raw data */
	public static boolean showData = false;
	/* argument debugs printlogs printing extra info */
	public static boolean debug = false;

	public static String YELLOW = "\u001B[33m";
	public static String RED = "\u001B[31m]";
	public static String CYAN = "\u001B[36m]";
	public static String RESET = "\u001B[0m";

	public static void UpdateArguments(String args[])
	{
		
		/* Check for arguments */
		for (int i = 0; i < args.length; i++)
		{
			if(args[i].equals("-c"))
			{
				blockGetRequest = true;		
			}
			if(args[i].equals("-e"))
			{
				showData = true;
			}
			if(args[i].equals("-d"))
			{
				debug = true;
			}
		}
	}
	
	public static String GetProxyURL(String url)
	{
		HttpClient = new HttpClient();
		HostConfiguration hostConfig = new HostConfiguration();
		hostConfig.setProxy(proxyIP, proxyPort);
		

	}

	/* Get the Response from the given HTML address */
	public static HttpResponse<String> GetURL(String url) throws IOException, InterruptedException 
	{
		HttpClient client = HttpClient.newHttpClient();
		HttpRequest req = HttpRequest.newBuilder()
			.uri(URI.create(url))
			.header("User-Agent", "Dennis")
			.GET()
			.build();
		HttpResponse<String> response = client.send(req, HttpResponse.BodyHandlers.ofString());
		return response;
	}

	public static void SaveToFile(String data, String fileName){
		try
		{
			Files.writeString(Path.of(fileName), data);
			System.out.println("Saved to file successfully! (" + fileName + ")");
		}catch(Exception e)
		{
			System.out.println("FileWriteFailed:" + e);
		}
	}

	/* parse for and return the listings and their sub datas */
	public static List<String> ParseListings(String data)
	{
		/* String to index by at the beginning of every new listing */
		String indexStr = "<a class=\"market_listing_row_link\"";
		String endingIndexStr = "</a>";
		int searchStartIndex = 0;

		List<String> listings = new ArrayList<>();
		String sortData = data;
		int firstIndex = 0;

		int counter = 0;

		while((firstIndex = sortData.indexOf(indexStr, searchStartIndex)) > -1)
		{
			int nextIndex = sortData.indexOf(endingIndexStr, firstIndex);

			/* Cap the final search to the length of the string if it ended */
			if(nextIndex < 1) 
			{
				if(debug) System.out.println("Parse Listing " + counter + " cannot find end of index.");
				nextIndex = firstIndex + 1;
			}

			searchStartIndex = nextIndex;
			
			/* Create the substring between the first and second index locations */
			String subStr = sortData.substring(firstIndex, nextIndex);
			listings.add(subStr);

			counter++;
		}
		return listings;
	}

	/* Compile the listings into listing objects that contain important listing data */
	public static List<Listing> CreateListings(List<String> listingStrings)
	{
		List<Listing> returnListings = new ArrayList<>();
		for(int i = 0; i < listingStrings.size(); i++)
		{
			/* Loop listings strings and parse for data before creating listing object */
			String item = listingStrings.get(i);
			String name = "Undefined";
			/* parse the string for the NAME */
			String beginString = "data-hash-name=\"";
			int nameBegin = item.indexOf(beginString);
			int nameEnd = -1;
			if(nameBegin > 0) nameEnd = item.indexOf("\">", nameBegin);

			if(nameBegin <0 || nameEnd < 0)
			{
				System.out.println(RED + "Could not parse Listing String for name");
				System.out.printf("Cannot find:%s\n", nameBegin < 0 ? "beginIndex" : "endIndex" + RESET);
			}
			else
			{
				name = item.substring(nameBegin + beginString.length(), nameEnd).replace(" ", "_");
			}

			/* Parse for the QUANTITY */
			String indexSearchString = "data-qty=\"";
			String indexSearchStringEnding = "\"";
			int quantityBegin = item.indexOf(indexSearchString);
			int quantityEnd = -1; 
			int quantityValue = -1;
			if(quantityBegin > 0) 
			{
				quantityEnd = item.indexOf(indexSearchStringEnding,quantityBegin + indexSearchString.length());
			}
			if(quantityBegin < 0 || quantityEnd < 0)
			{
				System.out.println(RED + "Coult not parse listing string for quantity" + RESET);
			}
			else
			{
				String valueString = item.substring(quantityBegin + indexSearchString.length(), quantityEnd);
				quantityValue = Integer.valueOf(valueString);
			}
			
			/* Parse for the PRICE !!!IMPORTANT!!!*/
			float price = -1f;
			String priceIndexString = "data-currency=\"1\">$";
			String priceIndexStringEnd = "<";
			int priceIndexStart = item.indexOf(priceIndexString);
			int priceIndexEnd = -1;
			if(priceIndexStart > 0) priceIndexEnd = item.indexOf(priceIndexStringEnd, priceIndexStart);
			if(priceIndexStart < 0 || priceIndexEnd < 0)
			{
				System.out.println(RED + "Could not parse listing string for price" + RESET);
			}
			else
			{
				String priceString = item.substring(priceIndexStart + priceIndexString.length(), priceIndexEnd);
				price = Float.valueOf(priceString);
			}

			/* Parse for the URL */
			String url = "Undefined";
			String urlStartIndexString = "href=\"";
			String urlEndIndexString = "\"";
			int urlStartIndex = item.indexOf(urlStartIndexString);
			int urlEndIndex = -1;
			if(urlStartIndex > 0)
			{
				urlEndIndex = item.indexOf(urlEndIndexString, urlStartIndex + urlStartIndexString.length());
			}
			if(urlStartIndex < 0 || urlEndIndex < 0)
			{
				System.out.println(RED + "Could not parse listing string for url" + RESET);
			}
			else
			{
				url = item.substring(urlStartIndex + urlStartIndexString.length(), urlEndIndex);
			}
			

			Listing listedItem = new Listing(name, price, url, quantityValue);
			returnListings.add(listedItem);
		}
		return returnListings;
	}

	public static List<Listing> GetPage(String[] args, int pageNumber)
	{
		/* Organize the URL to request */
		String appid = "252490";
		int itemOffset = (pageNumber - 1) * 10; // Calculate item offset claculation (10 items per page)
		String url = "https://steamcommunity.com/market/search?appid="
			+ appid 
			+ "&start=" + itemOffset;

		HttpResponse<String> response;
		String data;
		System.out.println("URL:" + url);
		if(blockGetRequest)
		{
			System.out.println(CYAN + "Skipping html GET" + RESET);
		}
		else
		{
			try
			{
				response = GetURL(url);
				data = response.body();
				//System.out.println("Status:" + response.statusCode());
			} catch(Exception e)
			{
				System.out.println(e);
				return null;
			}

			/* Write the output of the HTTP GET to file text format */
			SaveToFile(data, "ls_out_" + appid);
		}

		/* Read file into memory just incase the GET was skipped */
		try
		{
			data = Files.readString(Path.of("ls_out_" + appid));
		} catch(Exception e)
		{
			System.out.println(RED + "FileRead fail - Does it exist?");
			System.out.println(e + RESET);
			return null;
		}

		/* parse data from the parsed listings and compile into a list of listing objects */
		List<String> stringListings = ParseListings(data);
		List<Listing> pageTradeListings = CreateListings(stringListings);

		if(showData)
		{
			for(int i = 0; i < stringListings.size(); i++)
			{
				System.out.println(stringListings.get(i));
			}
		}

		for(int i = 0; i < pageTradeListings.size(); i++)
		{
			if(debug) System.out.println(YELLOW + "|====================|\n" + RESET
					+ (i+1) + ":" + pageTradeListings.get(i));
		}
			
		return pageTradeListings;
	}

	/* Retrieve the literally the data from the main item page */
	public static void GetBuySellOrder(Listing item)
	{
		String rawItemPage = "";
		try
		{
			HttpResponse<String> response = GetURL(item.url);
			rawItemPage = response.body();
			if(debug) System.out.println("Retrieved Item TempData! - Status:" + response.statusCode());
			/* Save to file */
			SaveToFile(rawItemPage, "items/itempage_" + item.name);
		}catch(Exception e)
		{
			System.out.println(RED + "Failed to fetch item listing:" + e + RESET);
		}

		/* We have to go to a second link in order to get the data stuff! */
		/* First find the item id for the data link */
		String itemMarketId = "Undefined";
		String idIndexStringStart = "Market_LoadOrderSpread( ";
		String idIndexStringEnd = " )";
		int idIndexStart = rawItemPage.indexOf(idIndexStringStart);
		int idIndexEnd = -1;
		if(idIndexStart > 0) idIndexEnd = rawItemPage.indexOf(idIndexStringEnd, idIndexStart);

		if(idIndexStart < 0 || idIndexEnd < 0)
		{
			System.out.println(RED + "Could not Parse Market item ID!" + RESET);
		}
		else
		{
			itemMarketId = rawItemPage.substring(idIndexStart + idIndexStringStart.length(), idIndexEnd);
			if(debug) System.out.println("ItemMarketId:" + itemMarketId);
		}
		/* assign the id to the item */
		item.marketId = itemMarketId;

		/* Gets the HTML for the Buy Sell orders !!! */
		String rawBuySellOrders = "";
		String marketUrl = "https://steamcommunity.com/market/itemordershistogram?country=US&language=english&"
			+ "currency=1&item_nameid="
			+ itemMarketId;
		try
		{
			if(debug) System.out.println("Getting:" + marketUrl);
			HttpResponse<String> response = GetURL(marketUrl);
			rawBuySellOrders = response.body();
			if(debug) System.out.println("Market Data Success!");
			/* Save to file */
			SaveToFile(rawBuySellOrders, "items/buysellorder_" + item.name);
		}catch(Exception e)
		{
			System.out.println(RED + "Could not retrive market data!");
			System.out.println(e + RESET);
		}
		
		/*========================================*/
		/* Parse for marketing data !!!big one!!! */
		List<MarketNode> marketData = new ArrayList<>();

		String rawMarketData = "Undefined";

		String marketIndexStartString = "var line1=[";
		String marketIndexEndString = "]]";
		int marketIndexStart = rawItemPage.indexOf(marketIndexStartString);
		int marketIndexEnd = -1;
		if(marketIndexStart > 0) marketIndexEnd = rawItemPage.indexOf(marketIndexEndString, marketIndexStart);

		if(marketIndexEnd < 0 || marketIndexStart < 0)
		{
			System.out.println(RED + "Could NOT parse the MARKET DATA" + RESET);
		}
		else
		{
			/* Adds 1 character spacing to the end so that it captures the closing ] of the list */
			rawMarketData = rawItemPage.substring(marketIndexStart + marketIndexStartString.length(), marketIndexEnd + 1);
		}
		
		/* Collect market data nodes */
		if(debug) System.out.println("Collecting each index");
		int openBracket = rawMarketData.indexOf("[");
		int closeBracket = rawMarketData.indexOf("]");
		if(openBracket < 0) System.out.println(RED + "Cannot find market list begin" + RESET);
		while(openBracket >= 0)
		{

			openBracket = rawMarketData.indexOf("[", closeBracket);
			if(openBracket > 0) closeBracket = rawMarketData.indexOf("]",openBracket);
			
			/* Chcek to make sure that the whole thing is complete, if not, exit */
			if(openBracket < 0 || closeBracket < 0)
			{
				// Data ended here
				break;
			}

			MarketNode node;

			String dateString;
			TimeStamp date;
			float price = -1f;
			int amountSold = -1;
			
			String raw = rawMarketData.substring(openBracket, closeBracket);

			int dateStart = openBracket + 2;
			int dateEnd = rawMarketData.indexOf("\"", dateStart);
			dateString = rawMarketData.substring(dateStart, dateEnd);
			int monthEnd = dateString.indexOf(" ");
			String month = dateString.substring(0, monthEnd);

			int dayStart = monthEnd + 1;
			String dayString = dateString.substring(dayStart, dayStart + 2);
			int day = Integer.valueOf(dayString);

			int yearStart = dayStart + 3;
			String yearString = dateString.substring(yearStart, yearStart + 4);
			int year = Integer.valueOf(yearString);

			int hourStart = yearStart + 6;
			String hourString = dateString.substring(hourStart, hourStart + 1);
			int hour = Integer.valueOf(hourString);

			date = new TimeStamp(year, month, day, hour);
			/* Convert the timestamp hour from UTC time to EST time */
			date.UTCtoEST();

			int priceStart = dateEnd + 2;
			int priceEnd = rawMarketData.indexOf(",", priceStart);
			String priceString= rawMarketData.substring(priceStart, priceEnd);
			price = Float.valueOf(priceString);

			int amountStart = priceEnd + 2;
			int amountEnd = closeBracket - 1;
			String amountSoldString = rawMarketData.substring(amountStart, amountEnd);
			amountSold = Integer.valueOf(amountSoldString);

			node = new MarketNode(date, price, amountSold);
			if(showData) System.out.println(node);

		}

	}

	public static void main(String[] args)
	{
		UpdateArguments(args);
		System.out.println("S T E A M | T R A D E R");
		int pageNumber = 2;
		System.out.println("Retreiving Page [" + pageNumber + "]");
		List<Listing> pageListings = GetPage(args, pageNumber);
		if(!blockGetRequest) GetBuySellOrder(pageListings.get(0));
	}
}
