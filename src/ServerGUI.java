import javax.swing.*;
import java.awt.*;
import java.net.*;
import java.time.format.DateTimeFormatter;
import java.io.*;
import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dictionary Server with GUI Dashboard
 */
public class ServerGUI extends JFrame {
    private JTextArea logArea ;
    private JLabel connectionLabel ;
    private JButton startStopButton ;
    
    // Set by the server thread, read by the GUI thread
    private volatile ServerSocket serverSocket ;
    private volatile boolean isRunning = false ;
    private AtomicInteger activeConnections = new AtomicInteger(0) ;
    private DictionaryManager dm ;

    // Changed by the server thread, the client threads and the GUI thread
    private final Set<Socket> clientSockets = ConcurrentHashMap.newKeySet() ;

    public ServerGUI(int port, String filePath){
        this.dm = new DictionaryManager(filePath, this) ;
        initialGUI(port) ;
    }

    public void initialGUI(int port){
        setTitle("Dictionary Server Dashboard") ;
        setSize(500, 400) ;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE) ;
        setLayout(new BorderLayout(10, 10)) ;

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT)) ;
        connectionLabel = new JLabel("Active Connections: 0") ;
        topPanel.add(connectionLabel) ;
        add(topPanel, BorderLayout.NORTH) ;

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setBackground(Color.BLACK);
        logArea.setForeground(Color.GREEN);
        add(new JScrollPane(logArea), BorderLayout.CENTER);

        startStopButton = new JButton("Start Server");
        startStopButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                toggleServer(port) ;
            }
        });
        add(startStopButton, BorderLayout.SOUTH);

        setLocationRelativeTo(null);
    }

    
    private void updateUIStatus( boolean running ) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                if( running ) {
                    startStopButton.setText("Stop Server") ;
                    startStopButton.setBackground(Color.RED) ;
                    startStopButton.setOpaque(true) ;
                } // if
                else {
                    startStopButton.setText("Start Server") ;
                    startStopButton.setBackground(null) ;
                    startStopButton.setOpaque(false) ;
                } // else
            }
        });
    }


    private void startServer(int port) {
        Thread serverThread = new Thread(new Runnable() {
            @Override
            public void run() {
                try{
                    serverSocket = new ServerSocket(port) ;
                    isRunning = true ;

                    updateUIStatus(true) ;
                    log("Server started on port " + port) ;

                    while(isRunning){
                        try{
                            Socket client = serverSocket.accept() ;
                            clientSockets.add(client) ;
                            new Thread(new ClientHandler(client, dm, ServerGUI.this)).start();
                        }
                        catch( IOException ioe) {
                            if (isRunning) {
                                log("Accept Error: " + ioe.getMessage()) ;
                            } // if
                        }
                        
                    } // while
                }
                catch( IOException ioe) {
                    log("Server startup failed: " + ioe.getMessage()) ;
                }
            }   
        }) ;
        serverThread.start() ;
    }

    private void stopServer(){
        try{
            isRunning = false ;
            if( serverSocket != null && !serverSocket.isClosed()){
                serverSocket.close() ;
            } // if

            for( Socket client : clientSockets ){
                if( client != null && !client.isClosed() ){
                    try {
                        client.close() ;
                    } 
                    catch (IOException e) {
                        log("Error closing client socket: " + e.getMessage()) ;
                    }
                } // if
            } // for

            clientSockets.clear() ;
            updateUIStatus(false) ;
            log("Server stopped.") ;
        }
        catch( IOException ioe) {
            log("Error occurred while stopping server: " + ioe.getMessage()) ;
        }
    }

    private void toggleServer(int port) {
        if (!isRunning) {
            startServer(port);
        } // if
        else {
            stopServer();
        } // else
    }

    
    public void log(final String message) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                DateTimeFormatter dtf = DateTimeFormatter.ofPattern("HH:mm:ss");
                String timeStr = java.time.LocalTime.now().format(dtf);
                
                logArea.append(timeStr + " - " + message + "\n");
                logArea.setCaretPosition(logArea.getDocument().getLength());
            }
        });
    }

    public void removeClient( Socket client ){
        clientSockets.remove(client) ;
    }

    public void updateConnectionCount( int count ){
        int currentCount = activeConnections.addAndGet(count) ;
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                connectionLabel.setText("Active Connections: " + currentCount) ;
            }
        });
    }

    public static void main(String[] args){
        if( args.length != 2 ) {
            System.out.println("Usage: java -cp out ServerGUI <port> <file>") ;
            return ;
        } // if

        int tmpPort = 0 ;
        try{
            tmpPort = Integer.parseInt(args[0]) ;
        } 
        catch (NumberFormatException nfe) {
            System.out.println("Error: Port must be a valid integer.") ;
            return ;
        }

        String filePath = args[1] ;
        int port = tmpPort ;
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                ServerGUI gui = new ServerGUI( port, filePath ) ;
                gui.setVisible(true);
            }
        });
    }

}
