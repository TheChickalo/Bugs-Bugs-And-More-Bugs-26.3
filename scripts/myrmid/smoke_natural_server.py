#!/usr/bin/env python3
"""Dedicated server smoke test: real /locate, chunk generation, and save/reload.
Run from repository root on a disposable checkout. Requires Java 25 and Gradle.
"""
import os, re, subprocess, threading, queue, time, sys
from pathlib import Path

ROOT=Path(__file__).resolve().parents[2]
RUN=ROOT/"run"
RUN.mkdir(exist_ok=True)
(RUN/"eula.txt").write_text("eula=true\n")
SEEDS=[int(s) for s in os.environ.get("BBMB_SMOKE_SEEDS","42,314159,987654321").split(",")]
DIM="bugsbugsandmorebugs:elsewheredim"
STRUCTURE="bugsbugsandmorebugs:myrmid_settlement"
TIMEOUT=int(os.environ.get("BBMB_SMOKE_TIMEOUT","360"))
class Server:
    def __init__(self):
        self.q=queue.Queue()
        self.proc=subprocess.Popen(["bash","./gradlew","--no-daemon","--console=plain","runServer"],
            cwd=ROOT,stdin=subprocess.PIPE,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,bufsize=1)
        def read():
            for line in self.proc.stdout:
                print(line,end="",flush=True);self.q.put(line)
            self.q.put(None)
        threading.Thread(target=read,daemon=True).start()
    def expect(self,pattern,timeout=TIMEOUT):
        end=time.monotonic()+timeout
        while time.monotonic()<end:
            try: line=self.q.get(timeout=max(0.1,min(2,end-time.monotonic())))
            except queue.Empty: continue
            if line is None: raise RuntimeError("Server exited before "+pattern)
            m=re.search(pattern,line)
            if m:return m
        raise TimeoutError(pattern)
    def cmd(self,command):
        self.proc.stdin.write(command+"\n");self.proc.stdin.flush()
    def stop(self):
        if self.proc.poll() is None:
            self.cmd("stop")
            try:self.proc.wait(timeout=120)
            except subprocess.TimeoutExpired:self.proc.kill();self.proc.wait()
        if self.proc.returncode:raise RuntimeError(f"server exited {self.proc.returncode}")
    def kill(self):
        if self.proc.poll() is None:self.proc.kill();self.proc.wait()

def launch(seed):
    (RUN/"server.properties").write_text(f"level-name=myrmid-round3-{seed}\nlevel-seed={seed}\n"
        "online-mode=false\nview-distance=4\nsimulation-distance=4\nspawn-protection=0\n"
        "max-tick-time=120000\nenable-jmx-monitoring=false\nserver-port=25579\n")
    s=Server()
    try:s.expect(r'Done \([0-9.]+s\)!')
    except BaseException:s.kill();raise
    return s

def locate(s):
    s.cmd(f"execute in {DIM} positioned 0 80 0 run locate structure {STRUCTURE}")
    m=s.expect(r"(?i)nearest .*?(?:is at|at)\s+\[(-?\d+),\s*[^,]+,\s*(-?\d+)\]")
    return int(m.group(1)),int(m.group(2))

def mark(s,x,z,add=True):
    # 15x15 chunks around the located start; deliberately bounded test-only load.
    x0=(x//16-7)*16;z0=(z//16-7)*16
    x1=(x//16+7)*16+15;z1=(z//16+7)*16+15
    s.cmd(f"execute in {DIM} run forceload {'add' if add else 'remove'} {x0} {z0} {x1} {z1}")
    s.expect(r"(?i)(?:marked|unmarked|force loaded|force-loaded|forceload)")

def workers(s,x,z):
    s.cmd(f"execute in {DIM} positioned {x} 0 {z} if entity @e[type=bugsbugsandmorebugs:myrmid_worker,distance=..250]")
    m=s.expect(r"(?i)(?:test passed, count: (\d+)|test failed)")
    return int(m.group(1) or "0")

def await_workers(s,x,z):
    end=time.monotonic()+TIMEOUT
    while time.monotonic()<end:
        n=workers(s,x,z)
        if n>0:return n
        time.sleep(5)
    raise TimeoutError("no natural residents after generation")

for seed in SEEDS:
    start=time.monotonic()
    s=launch(seed)
    try:
        x,z=locate(s);print(f"seed {seed}: located {x},{z}",flush=True)
        mark(s,x,z)
        n=await_workers(s,x,z)
        # Allow deferred per-chunk activation to finish before taking persistence snapshot.
        time.sleep(15);n=workers(s,x,z)
        assert n>0
        s.cmd("save-all flush");s.expect(r"(?i)saved the game")
        mark(s,x,z,False);s.stop()
    except BaseException:s.kill();raise
    s=launch(seed)
    try:
        assert locate(s)==(x,z),"locate changed on restart"
        mark(s,x,z);after=await_workers(s,x,z);time.sleep(15);after=workers(s,x,z)
        assert after==n,(seed,"resident count changed",n,after)
        mark(s,x,z,False);s.stop()
    except BaseException:s.kill();raise
    print(f"seed {seed}: {n} residents before and after restart, elapsed {time.monotonic()-start:.1f}s",flush=True)
