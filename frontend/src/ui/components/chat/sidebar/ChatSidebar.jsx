import React from 'react';
import SubjectSelectGrid from './SubjectSelectGrid.jsx';
import ChatTreeCanvas from './ChatTreeCanvas.jsx';

function ChatSidebar({
    selectedSubject,
    onSubjectSelect,
    sessions,
    treesByRootSessionId,
    selectedRootSessionId,
    selectedChatPoint,
    onRootSessionSelect,
    onChatPointSelect,
    onOpenSession,
    loadingWorkspace,
    workspaceError,
    rootSessions
}) {
    const selectedTree = selectedRootSessionId ? treesByRootSessionId[selectedRootSessionId] : null;

    return (
        <div className="flex h-full min-w-0 flex-1 flex-col border-r border-slate-800 bg-slate-950">
            <div className="border-b border-slate-800 bg-slate-900/70">
                <div className="px-5 pt-4 text-xs font-semibold uppercase tracking-[0.25em] text-slate-400">
                    Subjects
                </div>
                <SubjectSelectGrid
                    onSubjectSelect={onSubjectSelect}
                    selectedSubject={selectedSubject}
                />
            </div>

            <div className="flex min-h-0 flex-1 flex-col">
                <div className="border-b border-slate-800 px-5 py-4">
                    <div className="mb-3 flex items-center justify-between">
                        <div>
                            <div className="text-xs font-semibold uppercase tracking-[0.25em] text-slate-500">
                                Playground
                            </div>
                            <div className="mt-1 text-sm text-slate-300">
                                {selectedSubject ? `Branch graph for ${selectedSubject.subjectName}` : 'Select a subject to load chat trees'}
                            </div>
                        </div>
                        <button
                            type="button"
                            onClick={onOpenSession}
                            disabled={!selectedSubject || loadingWorkspace}
                            className="rounded-full border border-cyan-400/40 bg-cyan-400/10 px-4 py-2 text-sm font-medium text-cyan-200 transition hover:bg-cyan-400/20 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            New root chat
                        </button>
                    </div>

                    <div className="flex flex-wrap gap-2">
                        {rootSessions.map((session) => {
                            const isActive = session.id === selectedRootSessionId;

                            return (
                                <button
                                    key={session.id}
                                    type="button"
                                    onClick={() => onRootSessionSelect(session.id)}
                                    className={`
                                        rounded-full border px-3 py-2 text-left text-sm transition
                                        ${isActive
                                            ? 'border-cyan-300 bg-cyan-300/15 text-cyan-100'
                                            : 'border-slate-700 bg-slate-900 text-slate-300 hover:border-slate-500 hover:bg-slate-800'
                                        }
                                    `}
                                >
                                    {session.title || 'Untitled root'}
                                </button>
                            );
                        })}
                    </div>
                </div>

                <div className="min-h-0 flex-1">
                    <ChatTreeCanvas
                        selectedSubject={selectedSubject}
                        sessions={sessions}
                        tree={selectedTree}
                        selectedChatPoint={selectedChatPoint}
                        onChatPointSelect={onChatPointSelect}
                        loading={loadingWorkspace}
                        error={workspaceError}
                    />
                </div>
            </div>
        </div>
    );
}

export default ChatSidebar;
