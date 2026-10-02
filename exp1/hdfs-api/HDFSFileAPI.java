import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class HDFSFileAPI {
    static Configuration conf = new Configuration();
    static final SimpleDateFormat SDF = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    // 1. 上传文件：若目标已存在，按 mode 追加(append)或覆盖(overwrite)
    static void upload(String local, String remote, String mode) throws Exception {
        FileSystem fs = FileSystem.get(conf);
        Path rPath = new Path(remote);
        if (fs.exists(rPath)) {
            if ("append".equalsIgnoreCase(mode)) {
                FSDataOutputStream out = fs.append(rPath);
                writeLocalToStream(local, out);
                out.close();
                System.out.println("目标文件已存在，内容已追加到末尾：" + remote);
            } else {
                FSDataOutputStream out = fs.create(rPath, true);
                writeLocalToStream(local, out);
                out.close();
                System.out.println("目标文件已存在，已覆盖原文件：" + remote);
            }
        } else {
            fs.copyFromLocalFile(new Path(local), rPath);
            System.out.println("文件上传成功：" + remote);
        }
        fs.close();
    }

    static void writeLocalToStream(String local, FSDataOutputStream out) throws Exception {
        FileInputStream in = new FileInputStream(local);
        byte[] buf = new byte[1024];
        int len;
        while ((len = in.read(buf)) > 0) out.write(buf, 0, len);
        in.close();
    }

    // 2. 下载文件：本地同名时自动重命名
    static void download(String remote, String localDir) throws Exception {
        FileSystem fs = FileSystem.get(conf);
        Path rPath = new Path(remote);
        String fileName = rPath.getName();
        String base = fileName, ext = "";
        int dot = fileName.lastIndexOf('.');
        if (dot > 0) {
            base = fileName.substring(0, dot);
            ext = fileName.substring(dot);
        }
        File localFile = new File(localDir, fileName);
        int i = 1;
        while (localFile.exists()) {
            localFile = new File(localDir, base + "_" + i + ext);
            i++;
        }
        if (i > 1) System.out.println("本地已存在同名文件，自动重命名为：" + localFile.getName());
        fs.copyToLocalFile(false, rPath, new Path(localFile.getAbsolutePath()), true);
        System.out.println("文件下载成功：" + localFile.getAbsolutePath());
        fs.close();
    }

    // 3. 将HDFS文件内容输出到终端
    static void cat(String remote) throws Exception {
        FileSystem fs = FileSystem.get(conf);
        FSDataInputStream in = fs.open(new Path(remote));
        BufferedReader br = new BufferedReader(new InputStreamReader(in));
        String line;
        while ((line = br.readLine()) != null) System.out.println(line);
        br.close();
        fs.close();
    }

    // 4. 显示文件的权限、大小、时间、路径等信息
    static void info(String remote) throws Exception {
        FileSystem fs = FileSystem.get(conf);
        printStatus(fs.getFileStatus(new Path(remote)));
        fs.close();
    }

    static void printStatus(FileStatus st) {
        System.out.println("权限：" + st.getPermission()
                + "    所有者：" + st.getOwner() + ":" + st.getGroup());
        System.out.println("大小：" + st.getLen() + " 字节"
                + "    修改时间：" + SDF.format(new Date(st.getModificationTime())));
        System.out.println("路径：" + st.getPath());
    }

    // 5. 递归输出目录下所有文件信息
    static void lsdir(String dir) throws Exception {
        FileSystem fs = FileSystem.get(conf);
        listRecursive(fs, new Path(dir));
        fs.close();
    }

    static void listRecursive(FileSystem fs, Path p) throws Exception {
        FileStatus[] list = fs.listStatus(p);
        for (FileStatus st : list) {
            printStatus(st);
            if (st.isDirectory()) listRecursive(fs, st.getPath());
        }
    }

    // 6. 创建文件：父目录不存在时自动创建
    static void createFile(String remote) throws Exception {
        FileSystem fs = FileSystem.get(conf);
        Path p = new Path(remote);
        Path parent = p.getParent();
        if (parent != null && !fs.exists(parent)) fs.mkdirs(parent);
        fs.create(p).close();
        System.out.println("文件已创建：" + remote);
        fs.close();
    }

    // 6. 删除文件
    static void removeFile(String remote) throws Exception {
        FileSystem fs = FileSystem.get(conf);
        Path p = new Path(remote);
        if (fs.exists(p)) {
            fs.delete(p, false);
            System.out.println("文件已删除：" + remote);
        } else {
            System.out.println("文件不存在：" + remote);
        }
        fs.close();
    }

    // 7. 创建目录：父目录不存在时自动创建
    static void mkdir(String dir) throws Exception {
        FileSystem fs = FileSystem.get(conf);
        fs.mkdirs(new Path(dir));
        System.out.println("目录已创建：" + dir);
        fs.close();
    }

    // 7. 删除目录：目录非空时不删除
    static void removeDir(String dir) throws Exception {
        FileSystem fs = FileSystem.get(conf);
        Path p = new Path(dir);
        if (!fs.exists(p)) {
            System.out.println("目录不存在：" + dir);
        } else if (fs.listStatus(p).length == 0) {
            fs.delete(p, false);
            System.out.println("空目录已删除：" + dir);
        } else {
            System.out.println("目录非空，不删除：" + dir);
        }
        fs.close();
    }

    // 8. 追加内容：position 为 head(开头) 或 tail(结尾)
    static void append(String contentFile, String remote, String position) throws Exception {
        FileSystem fs = FileSystem.get(conf);
        Path p = new Path(remote);
        byte[] add = readAllBytes(contentFile);
        if ("head".equalsIgnoreCase(position)) {
            FSDataInputStream in = fs.open(p);
            ByteArrayOutputStream old = new ByteArrayOutputStream();
            byte[] buf = new byte[1024];
            int len;
            while ((len = in.read(buf)) > 0) old.write(buf, 0, len);
            in.close();
            FSDataOutputStream out = fs.create(p, true);
            out.write(add);
            out.write(old.toByteArray());
            out.close();
            System.out.println("内容已追加到文件开头：" + remote);
        } else {
            FSDataOutputStream out = fs.append(p);
            out.write(add);
            out.close();
            System.out.println("内容已追加到文件末尾：" + remote);
        }
        fs.close();
    }

    static byte[] readAllBytes(String file) throws Exception {
        FileInputStream in = new FileInputStream(file);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[1024];
        int len;
        while ((len = in.read(buf)) > 0) bos.write(buf, 0, len);
        in.close();
        return bos.toByteArray();
    }

    // 9. 删除文件
    static void rm(String remote) throws Exception {
        removeFile(remote);
    }

    // 10. 移动文件
    static void mv(String src, String dst) throws Exception {
        FileSystem fs = FileSystem.get(conf);
        Path s = new Path(src), d = new Path(dst);
        Path dParent = d.getParent();
        if (dParent != null && !fs.exists(dParent)) fs.mkdirs(dParent);
        if (fs.rename(s, d)) {
            System.out.println("文件已从 " + src + " 移动到 " + dst);
        } else {
            System.out.println("移动失败：" + src + " -> " + dst);
        }
        fs.close();
    }

    static void usage() {
        System.out.println("用法：HDFSFileAPI <操作> [参数...]");
        System.out.println("upload/download/cat/info/lsdir/touch/rmfile/mkdir/rmdir/append/rm/mv");
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            usage();
            return;
        }
        String op = args[0];
        switch (op) {
            case "upload":
                upload(args[1], args[2], args.length > 3 ? args[3] : "overwrite");
                break;
            case "download":
                download(args[1], args[2]);
                break;
            case "cat":
                cat(args[1]);
                break;
            case "info":
                info(args[1]);
                break;
            case "lsdir":
                lsdir(args[1]);
                break;
            case "touch":
                createFile(args[1]);
                break;
            case "rmfile":
                removeFile(args[1]);
                break;
            case "mkdir":
                mkdir(args[1]);
                break;
            case "rmdir":
                removeDir(args[1]);
                break;
            case "append":
                append(args[1], args[2], args[3]);
                break;
            case "rm":
                rm(args[1]);
                break;
            case "mv":
                mv(args[1], args[2]);
                break;
            default:
                usage();
        }
    }
}
