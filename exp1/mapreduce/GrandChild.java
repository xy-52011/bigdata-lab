import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.Mapper;
import org.apache.hadoop.mapreduce.Reducer;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;

// 样例程序3：由child-parent关系表，通过单表自连接挖掘grandchild-grandparent关系
public class GrandChild {
    public static class GCMapper extends Mapper<LongWritable, Text, Text, Text> {
        public void map(LongWritable key, Text value, Context context)
                throws IOException, InterruptedException {
            String[] fields = value.toString().split("\\s+");
            if (fields.length < 2) return;
            String child = fields[0];
            String parent = fields[1];
            // 作为左表R1：连接键为parent，标记其孩子child（候选孙辈）
            context.write(new Text(parent), new Text("child#" + child));
            // 作为右表R2：连接键为child，标记其父母parent（候选祖辈）
            context.write(new Text(child), new Text("parent#" + parent));
        }
    }

    public static class GCReducer extends Reducer<Text, Text, Text, Text> {
        public void reduce(Text key, Iterable<Text> values, Context context)
                throws IOException, InterruptedException {
            List<String> children = new ArrayList<String>();
            List<String> parents = new ArrayList<String>();
            for (Text v : values) {
                String s = v.toString();
                if (s.startsWith("child#")) {
                    children.add(s.substring(6));
                } else if (s.startsWith("parent#")) {
                    parents.add(s.substring(7));
                }
            }
            // 笛卡尔积：孙辈 x 祖辈
            for (String c : children) {
                for (String p : parents) {
                    context.write(new Text(c), new Text(p));
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        Configuration conf = new Configuration();
        Job job = Job.getInstance(conf, "grandchild");
        job.setJarByClass(GrandChild.class);
        job.setMapperClass(GCMapper.class);
        job.setReducerClass(GCReducer.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);
        FileInputFormat.addInputPath(job, new Path(args[0]));
        FileOutputFormat.setOutputPath(job, new Path(args[1]));
        System.exit(job.waitForCompletion(true) ? 0 : 1);
    }
}
