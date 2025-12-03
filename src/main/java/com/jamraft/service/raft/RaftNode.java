package com.jamraft.service.raft;

import java.util.*;

public class RaftNode {

    public enum State {
        FOLLOWER, CANDIDATE, LEADER
    }

    private final int nodeId;
    private State state;
    private int currentTerm;
    private Integer votedFor;
    private int votesReceived;
    private long lastHeartbeat;
    private long electionTimeout;
    private final Random random = new Random();

    public RaftNode(int nodeId) {
        this.nodeId = nodeId;
        this.state = State.FOLLOWER;
        this.currentTerm = 0;
        this.votedFor = null;
        this.votesReceived = 0;
        this.lastHeartbeat = System.currentTimeMillis();
        resetElectionTimeout();
    }

    private void resetElectionTimeout() {
        this.electionTimeout = 150 + random.nextInt(150); // 150-300ms
    }

    public boolean isElectionTimeout() {
        return System.currentTimeMillis() - lastHeartbeat > electionTimeout;
    }

    public void startElection() {
        state = State.CANDIDATE;
        currentTerm++;
        votedFor = nodeId;
        votesReceived = 1; // Vote for self
        resetElectionTimeout();
        lastHeartbeat = System.currentTimeMillis();
        System.out.println("Node " + nodeId + " starting election for term " + currentTerm);
    }

    public boolean requestVote(int candidateId, int term) {
        if (term > currentTerm) {
            currentTerm = term;
            votedFor = null;
            state = State.FOLLOWER;
        }

        if (term == currentTerm && (votedFor == null || votedFor == candidateId)) {
            votedFor = candidateId;
            lastHeartbeat = System.currentTimeMillis();
            return true;
        }
        return false;
    }

    public void receiveVote() {
        votesReceived++;
    }

    public boolean hasMajority(int totalNodes) {
        return votesReceived > totalNodes / 2;
    }

    public void becomeLeader() {
        state = State.LEADER;
        System.out.println("Node " + nodeId + " became LEADER for term " + currentTerm);
    }

    public void becomeFollower() {
        if (state != State.FOLLOWER) {
            state = State.FOLLOWER;
            votedFor = null;
            votesReceived = 0;
        }
    }

    public void receiveHeartbeat(int leaderId, int term) {
        if (term >= currentTerm) {
            currentTerm = term;
            state = State.FOLLOWER;
            votedFor = null;
            lastHeartbeat = System.currentTimeMillis();
            resetElectionTimeout();
        }
    }

    public int getNodeId() {
        return nodeId;
    }

    public State getState() {
        return state;
    }

    public int getCurrentTerm() {
        return currentTerm;
    }

    public long getLastHeartbeat() {
        return lastHeartbeat;
    }

    public void updateHeartbeat() {
        this.lastHeartbeat = System.currentTimeMillis();
    }
}
