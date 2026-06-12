import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;

public class Directory {

    static HashMap<String, String> clients = new HashMap<>();
    static HashMap<String, Long> lastSeen = new HashMap<>();
   
    static HashMap<String, PrintWriter> clientWriters = new HashMap<>();

    public static void main(String[] args) {

        try {
            ServerSocket server = new ServerSocket(5555);
            System.out.println("Directory Server is running on port 5555");

            new Thread(() -> {
                while (true) {
                    try {
                        Thread.sleep(3000); 
                        String list = String.join(",", clients.keySet()); 
                        for (PrintWriter writer : clientWriters.values()) {
                            writer.println("CLIENT_LIST:" + list); 
                        }
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }).start(); 

            new Thread(() -> { 
                while (true) {
                    try {
                        Thread.sleep(3000); 
                        long currentTime = System.currentTimeMillis();
                        lastSeen.entrySet().removeIf(entry -> {
                            if (currentTime - entry.getValue() > 3000) { 
                                clients.remove(entry.getKey());
                                clientWriters.remove(entry.getKey());
                                System.out.println("Removed client: " + entry.getKey());
                                return true;
                            }
                            return false;
                        });
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }).start();

            while (true) { 
                Socket clientSocket = server.accept(); 
                System.out.println("Client connected: " + clientSocket.getInetAddress().getHostAddress());
                new Thread(() -> { 
                    handleClient(clientSocket); 
                }).start(); 
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void handleClient(Socket clientSocket) {
        try {
            BufferedReader in = new BufferedReader(
                    new InputStreamReader(clientSocket.getInputStream())

            ); 

            PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true); 
                                                                                    
            String data;

            while ((data = in.readLine()) != null) {
                String[] parts = data.split(":");

                String command = parts[0];

                if (command.equals("ALIVE")) {
                    String name = parts[1];
                    String port = parts[2];

                    clients.put(
                            name,
                            clientSocket.getInetAddress().getHostAddress() + ":" + port);

                    lastSeen.put(name, System.currentTimeMillis());
                    clientWriters.put(name, out);

                    System.out.println(clients);
                    System.out.println("Updated last seen: " + lastSeen);
                }

                else if (command.equals("GET_CLIENT")) {
                    String targetName = parts[1];

                    if (clients.containsKey(targetName)) {
                        out.println("CLIENT_INFO:" + targetName + ":" + clients.get(targetName));
                    } else {
                        out.println("ERROR:Client not found");
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try {
                clientSocket.close(); 
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
