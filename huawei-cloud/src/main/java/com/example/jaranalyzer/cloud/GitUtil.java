package com.example.jaranalyzer.cloud;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.transport.SshSessionFactory;
import org.eclipse.jgit.transport.sshd.JGitKeyCache;
import org.eclipse.jgit.transport.sshd.SshdSessionFactory;
import org.eclipse.jgit.transport.sshd.SshdSessionFactoryBuilder;
import org.eclipse.jgit.util.FS;

import java.io.File;
import java.io.IOException;

public class GitUtil {

    public static File initAndClone(String url,String localPathStr,String branch) throws Exception {
        File sshDir = new File(FS.DETECTED.userHome(), ".ssh");
        SshdSessionFactory sshdSessionFactory = new SshdSessionFactoryBuilder()
                .setPreferredAuthentications("publickey,keyboard-interactive,password")
                .setHomeDirectory(FS.DETECTED.userHome())
                .setSshDirectory(sshDir).build(new JGitKeyCache());
        SshSessionFactory.setInstance(sshdSessionFactory);
        File localPath = File.createTempFile(localPathStr, "");
        if(!localPath.delete()) {
            throw new IOException("Could not delete temporary file " + localPath);
        }

        System.out.println("Cloning from " + url + " to " + localPath);
        try (Git result = Git.cloneRepository()
                .setURI(url)
                .setDirectory(localPath).setBranch(branch)
                .call()) {
            System.out.println("Having repository: " + result.getRepository().getDirectory());
        }
        return localPath;
    }

    public static void main(String[] args) throws Exception {
        initAndClone("git@codehub.devcloud.cn-east-3.huaweicloud.com:e-Commence_ntt_kkgao00001/vehicle-admin-site.git","./downloaded-code1","release");
    }
}
