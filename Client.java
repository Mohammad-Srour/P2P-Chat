import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Scanner;
import java.net.ServerSocket;

public class Client {
    static String activeClients = "";
    static String pendingMessage = "";
    static Socket chatSocket = null;
    static PrintWriter chatOut = null;
    static boolean sendMessageMode = false;
    static boolean waitingForInfo = false;
    static boolean running = true;

    public static void main(String[] args) {
        System.out.println("Client is running");

        try {
            Scanner scanner = new Scanner(System.in);

            Socket socket;

            try {
                socket = new Socket("localhost", 5555);
                System.out.println("Connected to the directory server.");
            } catch (Exception e) {
                System.out.println("Could not connect to the directory server.");
                System.out.println("please start the directory server first and then run the client.");
                return;
            }

            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);

            BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream()));

            System.out.print("Enter your name: ");
            String name = scanner.nextLine();

            int port;
            while (true) {
                System.out.print("Enter your chat port: ");
                port = scanner.nextInt();
                try {
                    ServerSocket testSocket = new ServerSocket(port);
                    testSocket.close();
                    break; 
                } catch (Exception e) {
                    System.out.println("Port " + port + " is not available. Please choose another port.");
                }
            }

            int finalPort = port; 

            new Thread(() -> {
                try {
                    ServerSocket chatServer = new ServerSocket(finalPort);

                    while (true) {
                        Socket incomingChat = chatServer.accept();

                        System.out.println("\nNew chat connection from: "
                                + incomingChat.getInetAddress().getHostAddress());

                        BufferedReader chatIn = new BufferedReader(
                                new InputStreamReader(incomingChat.getInputStream()));

                        String chatMessage = chatIn.readLine();

                        System.out.println("Message received From: " + chatMessage);
                    }

                } catch (Exception e) {
                    e.printStackTrace();
                }
            }).start();

            
            new Thread(() -> {
                try {
                    while (true) {
                        out.println("ALIVE:" + name + ":" + finalPort);
                        Thread.sleep(1000);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }).start();


            new Thread(() -> {
                try {
                    String message;

                    while ((message = in.readLine()) != null) {

                        if (message.startsWith("CLIENT_LIST:")) {
                            String list = message.substring("CLIENT_LIST:".length());
                            activeClients = list;
                        } else if (message.startsWith("CLIENT_INFO:")) {
                            String info = message.substring("CLIENT_INFO:".length());
                            System.out.println("\nClient info: " + info);
                            waitingForInfo = false;
                            String[] parts = info.split(":");

                            String clientName = parts[0];
                            String ip = parts[1];
                            int chatPort = Integer.parseInt(parts[2]);

                            if (sendMessageMode) {
                                Socket chatSocket = new Socket(ip, chatPort);

                                PrintWriter chatOut = new PrintWriter(
                                        chatSocket.getOutputStream(),
                                        true);

                                chatOut.println(name + ": " + pendingMessage);

                                System.out.println("Message sent to " + clientName);

                                chatSocket.close();

                                sendMessageMode = false;
                                pendingMessage = "";
                            }
                        } else if (message.startsWith("ERROR:")) {
                            System.out.println(message);
                        }
                    }

                } catch (Exception e) {

                    if (running) {
                        System.out.println("\nDirectory server disconnected.");
                    }

                    running = false;
                    System.exit(0);
                }
            }).start();


            new Thread(() -> {
                try {
                    scanner.nextLine(); 

                    while (true) {

                        showMenu();

                        String choice = scanner.nextLine();

                        if (choice.equals("1")) {

                            System.out.println("Active clients: " + activeClients);

                        }  else if (choice.equals("2")) {

                            System.out.print("Enter client name: ");
                            String targetName = scanner.nextLine();

                            System.out.print("Enter message: ");
                            pendingMessage = scanner.nextLine();

                            if (!targetName.trim().isEmpty() && !pendingMessage.trim().isEmpty()) {
                                sendMessageMode = true;
                                waitingForInfo = true;

                                out.println("GET_CLIENT:" + targetName);
                            }
                            while (waitingForInfo) {
                                Thread.sleep(100);
                            }
                        } else if (choice.equals("3")) {
                            running = false;
                            System.out.println("Exiting");
                            socket.close(); 
                            System.exit(0);

                        } else {

                            System.out.println("Invalid choice.");

                        }
                    }

                } catch (Exception e) {

                    e.printStackTrace();

                }
            }).start();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void showMenu() {
        System.out.println("\n-----MENU-----");
        System.out.println("1. Show active clients");
        System.out.println("2. Chat with client");
        System.out.println("3. Exit");
        System.out.print("Please Enter Your Choice: ");
    }
}