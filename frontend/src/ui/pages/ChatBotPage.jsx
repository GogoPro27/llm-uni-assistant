import React, { useState } from 'react';
import ChatSidebar from "../components/chat/sidebar/ChatSidebar.jsx";
import ChatBot from "../components/chat/ChatBot.jsx";
import Navbar from "../components/common/Navbar.jsx";
import API from "../../api/endpoints.js";

async function loadWorkspaceData(subjectId) {
    const response = await API.chatSessions.getSessionsBySubjectId(subjectId);
    const sessions = (response || []).sort((a, b) => new Date(b.updatedAt) - new Date(a.updatedAt));
    const rootSessionIds = [...new Set(sessions.map((session) => session.rootSessionId ?? session.id))];

    const trees = await Promise.all(
        rootSessionIds.map(async (rootSessionId) => {
            try {
                const tree = await API.chatSessions.getSessionTree(rootSessionId);
                return [rootSessionId, tree];
            } catch (error) {
                console.error(`Error loading tree ${rootSessionId}:`, error);
                return [rootSessionId, null];
            }
        })
    );

    return {
        sessions,
        treesByRootSessionId: Object.fromEntries(trees.filter(([, tree]) => tree))
    };
}

function getRootSessions(sessions) {
    return sessions.filter((session) => session.parentSessionId == null || session.id === session.rootSessionId);
}

function getLatestNodeForTree(tree) {
    if (!tree?.nodes?.length) {
        return null;
    }

    return [...tree.nodes].sort((left, right) => {
        const leftDate = new Date(left.assistantCreatedAt || left.createdAt).getTime();
        const rightDate = new Date(right.assistantCreatedAt || right.createdAt).getTime();

        return rightDate - leftDate;
    })[0];
}

function buildSelectionFromRoot(rootSessionId, treesByRootSessionId) {
    const tree = treesByRootSessionId[rootSessionId];
    const latestNode = getLatestNodeForTree(tree);

    return {
        sessionId: latestNode?.sessionId ?? rootSessionId,
        rootSessionId,
        nodeId: latestNode?.nodeId ?? null,
        nodeSessionId: latestNode?.sessionId ?? null
    };
}

function ChatBotPage() {
    const [selectedSubject, setSelectedSubject] = useState(null);
    const [selectedRootSessionId, setSelectedRootSessionId] = useState(null);
    const [selectedChatPoint, setSelectedChatPoint] = useState(null);
    const [sessions, setSessions] = useState([]);
    const [treesByRootSessionId, setTreesByRootSessionId] = useState({});
    const [loadingWorkspace, setLoadingWorkspace] = useState(false);
    const [workspaceError, setWorkspaceError] = useState(null);

    const rootSessions = getRootSessions(sessions);

    const refreshWorkspace = async (subjectOverride = selectedSubject, preferredSelection = null) => {
        if (!subjectOverride?.id) {
            setSessions([]);
            setTreesByRootSessionId({});
            setSelectedRootSessionId(null);
            if (!preferredSelection) {
                setSelectedChatPoint(null);
            }
            return;
        }

        setLoadingWorkspace(true);
        setWorkspaceError(null);

        try {
            const workspace = await loadWorkspaceData(subjectOverride.id);
            const nextRootSessions = getRootSessions(workspace.sessions);

            setSessions(workspace.sessions);
            setTreesByRootSessionId(workspace.treesByRootSessionId);

            const isSameSubject = subjectOverride.id === selectedSubject?.id;
            const fallbackRootSessionId = nextRootSessions[0]?.id ?? null;
            const nextRootSessionId = preferredSelection?.rootSessionId
                ?? (isSameSubject ? selectedRootSessionId : null)
                ?? (isSameSubject ? selectedChatPoint?.rootSessionId : null)
                ?? fallbackRootSessionId;

            const hasRoot = nextRootSessions.some((session) => session.id === nextRootSessionId);
            const resolvedRootSessionId = hasRoot ? nextRootSessionId : fallbackRootSessionId;
            setSelectedRootSessionId(resolvedRootSessionId);

            if (preferredSelection) {
                setSelectedChatPoint(preferredSelection);
            } else if (resolvedRootSessionId) {
                setSelectedChatPoint((currentSelection) => {
                    if (currentSelection?.rootSessionId === resolvedRootSessionId) {
                        return currentSelection;
                    }

                    return buildSelectionFromRoot(resolvedRootSessionId, workspace.treesByRootSessionId);
                });
            } else {
                setSelectedChatPoint(null);
            }
        } catch (error) {
            console.error('Error loading chat workspace:', error);
            setWorkspaceError('Failed to load chat playground');
            setSessions([]);
            setTreesByRootSessionId({});
            setSelectedRootSessionId(null);
            setSelectedChatPoint(null);
        } finally {
            setLoadingWorkspace(false);
        }
    };

    const handleSubjectSelect = async (subject) => {
        setSelectedSubject(subject);
        await refreshWorkspace(subject);
    };

    const handleRootSessionSelect = (rootSessionId) => {
        setSelectedRootSessionId(rootSessionId);
        setSelectedChatPoint(buildSelectionFromRoot(rootSessionId, treesByRootSessionId));
    };

    const handleChatPointSelect = (chatPoint) => {
        setSelectedChatPoint(chatPoint);
        if (chatPoint?.rootSessionId) {
            setSelectedRootSessionId(chatPoint.rootSessionId);
        }
    };

    const handleOpenSession = async () => {
        if (!selectedSubject?.id) {
            return;
        }

        try {
            const created = await API.chatSessions.openSession(selectedSubject.id);
            const nextSelection = {
                sessionId: created.sessionId,
                rootSessionId: created.rootSessionId ?? created.sessionId,
                nodeId: null,
                nodeSessionId: null
            };

            setSelectedRootSessionId(nextSelection.rootSessionId);
            await refreshWorkspace(selectedSubject, nextSelection);
        } catch (error) {
            console.error('Error opening new root session:', error);
            setWorkspaceError('Failed to open a new playground');
        }
    };

    return (
        <div className="flex flex-col h-full bg-slate-950">
            <Navbar />
            <div className="flex flex-1 min-h-0">
                <ChatSidebar
                    selectedSubject={selectedSubject}
                    onSubjectSelect={handleSubjectSelect}
                    sessions={sessions}
                    treesByRootSessionId={treesByRootSessionId}
                    selectedRootSessionId={selectedRootSessionId}
                    selectedChatPoint={selectedChatPoint}
                    onRootSessionSelect={handleRootSessionSelect}
                    onChatPointSelect={handleChatPointSelect}
                    onOpenSession={handleOpenSession}
                    loadingWorkspace={loadingWorkspace}
                    workspaceError={workspaceError}
                    rootSessions={rootSessions}
                />
                <ChatBot
                    selectedChatPoint={selectedChatPoint}
                    onChatPointChange={handleChatPointSelect}
                    onWorkspaceRefresh={(selection) => refreshWorkspace(selectedSubject, selection)}
                />
            </div>
        </div>
    );
}

export default ChatBotPage;
