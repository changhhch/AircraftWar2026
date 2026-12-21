package edu.hitsz.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/**
 * 飞机大战联机对战服务端（Java SE，独立运行于 PC）。
 *
 * <p>职责（参考实验5 PDF 的 C/S 架构）：</p>
 * <ol>
 *   <li>配对开局：凑齐 2 名玩家后向双方广播 START；</li>
 *   <li>消息转发：任一方发送的分数实时转发给对端；</li>
 *   <li>结算裁决：双方均发送 GAMEOVER 后向双方广播最终结果。</li>
 * </ol>
 *
 * <p>协议（文本行）：</p>
 * <ul>
 *   <li>客户端 → 服务端：{@code SCORE:<int>}、{@code GAMEOVER:<int>}</li>
 *   <li>服务端 → 客户端：{@code START}、{@code PEER:<int>}、{@code RESULT:<yourScore>:<peerScore>}</li>
 * </ul>
 *
 * <p>运行：{@code java edu.hitsz.server.GameServer}，监听 8888 端口。</p>
 *
 * @author hitsz
 */
public class GameServer {

    private static final int PORT = 8888;

    public static void main(String[] args) throws IOException {
        ServerSocket serverSocket = new ServerSocket(PORT);
        System.out.println("GameServer 启动，监听端口 " + PORT + "，等待玩家加入...");
        while (true) {
            try {
                Socket s1 = serverSocket.accept();
                System.out.println("玩家1已连接: " + s1.getRemoteSocketAddress());
                Socket s2 = serverSocket.accept();
                System.out.println("玩家2已连接: " + s2.getRemoteSocketAddress());
                // 凑齐2人，开一局
                new Thread(new Match(s1, s2)).start();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * 一局对战的转发逻辑：两个玩家之间的消息桥。
     */
    static class Match implements Runnable {
        private record FinishedScore(int player, int score) {}

        private final Socket s1;
        private final Socket s2;

        Match(Socket s1, Socket s2) {
            this.s1 = s1;
            this.s2 = s2;
        }

        @Override
        public void run() {
            try {
                PrintWriter out1 = new PrintWriter(s1.getOutputStream(), true);
                PrintWriter out2 = new PrintWriter(s2.getOutputStream(), true);
                BufferedReader in1 = new BufferedReader(new InputStreamReader(s1.getInputStream()));
                BufferedReader in2 = new BufferedReader(new InputStreamReader(s2.getInputStream()));

                // 广播开局
                out1.println("START");
                out2.println("START");

                // 用两个线程分别读取双方消息并转发
                BlockingQueue<FinishedScore> doneQ = new ArrayBlockingQueue<>(2);
                Thread t1 = forwardThread(1, in1, out2, doneQ);
                Thread t2 = forwardThread(2, in2, out1, doneQ);
                t1.start();
                t2.start();

                // 等待双方都结束
                // 结束消息按到达顺序入队，按玩家身份归位后再分别返回己方和对方的分数。
                FinishedScore first = doneQ.take();
                FinishedScore second = doneQ.take();
                int score1 = first.player() == 1 ? first.score() : second.score();
                int score2 = first.player() == 2 ? first.score() : second.score();
                out1.println("RESULT:" + score1 + ":" + score2);
                out2.println("RESULT:" + score2 + ":" + score1);
                System.out.println("对局结束: P1=" + score1 + " P2=" + score2);

                s1.close();
                s2.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        /**
         * 读取一方的消息，分数转发给对端（PEER:），结束消息入队。
         */
        private Thread forwardThread(int player, BufferedReader in, PrintWriter peerOut,
                                     BlockingQueue<FinishedScore> doneQ) {
            return new Thread(() -> {
                try {
                    String line;
                    int finalScore = -1;
                    while ((line = in.readLine()) != null) {
                        if (line.startsWith("SCORE:")) {
                            String score = line.substring("SCORE:".length());
                            // 直接转发现有分数，另一方无需等到双方对局结束。
                            peerOut.println("PEER:" + score);
                        } else if (line.startsWith("GAMEOVER:")) {
                            finalScore = Integer.parseInt(line.substring("GAMEOVER:".length()));
                            break;
                        }
                    }
                    doneQ.put(new FinishedScore(player, finalScore));
                } catch (Exception e) {
                    try {
                        doneQ.put(new FinishedScore(player, -1));
                    } catch (InterruptedException ignored) {
                    }
                }
            }, "P" + player + "-forward");
        }
    }
}
