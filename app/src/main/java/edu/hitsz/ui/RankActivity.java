package edu.hitsz.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

import edu.hitsz.R;
import edu.hitsz.dao.PlayerRecord;
import edu.hitsz.dao.RecordDaoImpl;

/**
 * 排行榜 Activity：用 ListView + BaseAdapter 展示得分记录，支持单行删除。
 *
 * <p>对应 Swing 版 {@code RankingPanel}。数据来自 {@link RecordDaoImpl}（SQLite），
 * 按难度从 Intent 取。Adapter 内部绑定删除按钮事件，封装交互逻辑。</p>
 *
 * @author hitsz
 */
public class RankActivity extends AppCompatActivity {

    private RecordDaoImpl dao;
    private List<PlayerRecord> records;
    private RankAdapter adapter;
    private TextView tvTitle;
    private String difficulty;
    private String host;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rank);

        difficulty = getIntent().getStringExtra("difficulty");
        if (difficulty == null) {
            difficulty = "EASY";
        }
        host = getIntent().getStringExtra("host");
        dao = new RecordDaoImpl(this, difficulty);

        tvTitle = findViewById(R.id.tvRankTitle);
        tvTitle.setText(getString(R.string.rank_title) + " - " + difficulty);

        records = dao.getAllRecords();
        adapter = new RankAdapter();

        ListView lvRank = findViewById(R.id.lvRank);
        // 实验四：列表交给适配器渲染，修改成绩后刷新数据并通知适配器。
        lvRank.setAdapter(adapter);

        // 实验5：查看云榜单（HTTP 拉取）
        findViewById(R.id.btnCloud).setOnClickListener(v -> fetchCloudRank());

        // 实验4：手动添加记录
        findViewById(R.id.btnAdd).setOnClickListener(v -> showAddRecordDialog());

        // 返回主菜单
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    /**
     * 手动添加一条排行榜记录（对应 PDF 示例的"+ 添加记录"按钮）。
     */
    private void showAddRecordDialog() {
        final EditText etName = new EditText(this);
        etName.setHint(R.string.enter_player_name);
        final EditText etScore = new EditText(this);
        etScore.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        etScore.setHint(R.string.enter_score);
        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(50, 30, 50, 10);
        layout.addView(etName);
        layout.addView(etScore);

        new AlertDialog.Builder(this)
                .setTitle(R.string.add_record)
                .setView(layout)
                .setPositiveButton(R.string.confirm, (d, w) -> {
                    String name = etName.getText().toString().trim();
                    if (name.isEmpty()) {
                        name = "Player";
                    }
                    int score;
                    try {
                        score = Integer.parseInt(etScore.getText().toString().trim());
                    } catch (NumberFormatException e) {
                        Toast.makeText(this, "得分无效", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    dao.addRecord(new PlayerRecord(name, score));
                    records = dao.getAllRecords();
                    adapter.notifyDataSetChanged();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /**
     * 子线程拉取云端排行榜，回主线程刷新列表。
     */
    private void fetchCloudRank() {
        Toast.makeText(this, "正在拉取云榜单...", Toast.LENGTH_SHORT).show();
        // 联机时复用用户输入的主机地址。单机从模拟器访问电脑上的云榜服务。
        final String h = host != null ? host : "10.0.2.2";
        new Thread(() -> {
            edu.hitsz.dao.CloudRankClient cloud = new edu.hitsz.dao.CloudRankClient(h);
            List<PlayerRecord> cloudRecords = cloud.fetch(difficulty);
            runOnUiThread(() -> {
                if (cloudRecords.isEmpty()) {
                    Toast.makeText(this, "云榜单为空或获取失败", Toast.LENGTH_SHORT).show();
                } else {
                    records = cloudRecords;
                    tvTitle.setText("云" + getString(R.string.rank_title) + " - " + difficulty);
                    adapter.notifyDataSetChanged();
                }
            });
        }).start();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    /**
     * 自定义 Adapter：管理排行榜数据，负责行视图复用与删除交互。
     */
    private class RankAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return records.size();
        }

        @Override
        public PlayerRecord getItem(int position) {
            return records.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            ViewHolder holder;
            if (convertView == null) {
                convertView = LayoutInflater.from(RankActivity.this)
                        .inflate(R.layout.item_rank, parent, false);
                holder = new ViewHolder();
                holder.tvRankNo = convertView.findViewById(R.id.tvRankNo);
                holder.tvName = convertView.findViewById(R.id.tvName);
                holder.tvScore = convertView.findViewById(R.id.tvScore);
                holder.tvTime = convertView.findViewById(R.id.tvTime);
                holder.btnDelete = convertView.findViewById(R.id.btnDelete);
                convertView.setTag(holder);
            } else {
                holder = (ViewHolder) convertView.getTag();
            }

            PlayerRecord r = getItem(position);
            int rank = position + 1;
            holder.tvRankNo.setText(String.valueOf(rank));
            holder.tvName.setText(r.getPlayerName());
            holder.tvScore.setText(String.valueOf(r.getScore()));
            holder.tvTime.setText(r.getFormattedTime());

            // 第一名高亮
            if (rank == 1) {
                holder.tvName.setTextColor(getColor(R.color.rank_first));
            } else {
                holder.tvName.setTextColor(getColor(R.color.white));
            }

            holder.btnDelete.setOnClickListener(v -> {
                new AlertDialog.Builder(RankActivity.this)
                        .setTitle("删除记录")
                        .setMessage("确定删除第" + rank + "名记录？")
                        .setPositiveButton("确定", (dialog, which) -> {
                            dao.deleteRecord(rank);
                            records = dao.getAllRecords();
                            notifyDataSetChanged();
                        })
                        .setNegativeButton("取消", null)
                        .show();
            });

            return convertView;
        }
    }

    private static class ViewHolder {
        TextView tvRankNo;
        TextView tvName;
        TextView tvScore;
        TextView tvTime;
        Button btnDelete;
    }
}
