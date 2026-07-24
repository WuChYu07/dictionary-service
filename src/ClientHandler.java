import java.io.*;
import java.net.*;
import java.util.*;

/**
 * Client Handler for processing client requests in a separate thread
 * Author: [ChengYuan Wu]
 * Student ID: [1733129]
 */
public class ClientHandler implements Runnable {
    Socket client ;
    DictionaryManager dm ;
    ServerGUI serverGUI ;

    public ClientHandler(Socket client, DictionaryManager dm, ServerGUI serverGUI){
        this.client = client ;
        this.dm = dm ;
        this.serverGUI = serverGUI ;
    }

    @Override
    public void run() {
        try(
            BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream())) ;
            PrintWriter out = new PrintWriter(client.getOutputStream(), true) ;
        )
        {
            serverGUI.updateConnectionCount(1) ;

            String inputLine ;
            while ((inputLine = in.readLine()) != null) {
                String[] parts = inputLine.split(":") ;
                long threadId = Thread.currentThread().getId();
                if( parts.length < 3 ){
                    out.println("Error: Invalid command format.") ;
                    serverGUI.log("[Thread-" + threadId + "]" + " Received incomplete command: " + inputLine);
                    continue ;
                } // if
                String command = parts[0].trim().toUpperCase() ;
                String response = "Error: Invalid command." ;
                List<String> meanings = null ;
                try{
                    switch(command){
                        case "SEARCH":
                            meanings = dm.search(parts[1].trim(), parts[2].trim()) ;
                            response = String.join("|", meanings) ;
                            serverGUI.log("[Thread-" + threadId + "]" + " Executed: " + command + " for word: " + parts[1]) ;
                            break ;
                        case "ADD":
                            meanings = new ArrayList<>(Arrays.asList(parts[2].trim().split("\\|"))) ;
                            response = dm.addWord(parts[1].trim(), meanings, parts[3].trim()) ;
                            serverGUI.log("[Thread-" + threadId + "]" + " Executed: " + command + " for word: " + parts[1]) ;
                            break ;
                        case "REMOVE":
                            response = dm.removeWord(parts[1].trim(), parts[2].trim()) ;
                            serverGUI.log("[Thread-" + threadId + "]" + " Executed: " + command + " for word: " + parts[1]) ;
                            break ;
                        case "UPDATE":
                            serverGUI.log("Processing ADDMEANING for " + parts[1] + " (Delayed " + parts[3] + "ms)");
                            response = dm.updateMeaning(parts[1].trim(), parts[2].trim(), parts[3].trim(), parts[4].trim()) ;
                            serverGUI.log("Completed ADDMEANING for " + parts[1]);
                            serverGUI.log("[Thread-" + threadId + "]" + " Executed: " + command + " for word: " + parts[1]) ;
                            break ;
                        case "ADDMEANING":
                            response = dm.addAdditionalMeanings(parts[1].trim(), parts[2].trim(), parts[3].trim()) ;
                            serverGUI.log("[Thread-" + threadId + "]" + " Executed: " + command + " for word: " + parts[1]) ;
                            break ;
                    }
                
                }
                catch( ArrayIndexOutOfBoundsException e ){
                    out.println("Error: Incomplete command parameters.") ;
                    serverGUI.log("[Thread-" + threadId + "]" + " Failed to execute: " + command + " due to incomplete parameters.") ;
                }
                
                out.println(response);
            }
        } 
        catch (IOException ioe) {
            System.out.println("I/O error: " + ioe.getMessage()) ;
        } 
        finally {
            try{
                client.close();
                serverGUI.updateConnectionCount(-1) ;
            } 
            catch (IOException ioe) {
                serverGUI.log("I/O error while closing client socket: " + ioe.getMessage()) ;
            }
        }
    }
}
