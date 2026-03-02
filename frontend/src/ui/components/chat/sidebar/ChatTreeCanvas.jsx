import React from 'react';

const NODE_WIDTH = 220;
const NODE_HEIGHT = 92;
const COLUMN_GAP = 110;
const ROW_GAP = 42;
const PADDING_X = 36;
const PADDING_Y = 28;
const SESSION_COLORS = [
    { border: 'border-cyan-400/70', bg: 'bg-cyan-400/10', badge: 'bg-cyan-400/20 text-cyan-100' },
    { border: 'border-emerald-400/70', bg: 'bg-emerald-400/10', badge: 'bg-emerald-400/20 text-emerald-100' },
    { border: 'border-amber-400/70', bg: 'bg-amber-400/10', badge: 'bg-amber-400/20 text-amber-100' },
    { border: 'border-rose-400/70', bg: 'bg-rose-400/10', badge: 'bg-rose-400/20 text-rose-100' },
    { border: 'border-violet-400/70', bg: 'bg-violet-400/10', badge: 'bg-violet-400/20 text-violet-100' },
    { border: 'border-sky-400/70', bg: 'bg-sky-400/10', badge: 'bg-sky-400/20 text-sky-100' }
];

function getSessionStyle(sessionId, sessionOrder) {
    const index = sessionOrder.indexOf(sessionId);
    return SESSION_COLORS[index >= 0 ? index % SESSION_COLORS.length : 0];
}

function getPreview(text, fallback) {
    if (!text) {
        return fallback;
    }

    return text.length > 70 ? `${text.slice(0, 67)}...` : text;
}

function buildGraph(tree) {
    if (!tree) {
        return {
            items: [],
            positions: {},
            edges: [],
            width: 0,
            height: 0
        };
    }

    const localNodeIdsBySessionId = {};
    tree.nodes.forEach((node) => {
        if (!localNodeIdsBySessionId[node.sessionId]) {
            localNodeIdsBySessionId[node.sessionId] = [];
        }
        localNodeIdsBySessionId[node.sessionId].push(node.nodeId);
    });

    const actualItems = tree.nodes.map((node) => ({
        id: `node-${node.nodeId}`,
        kind: 'node',
        depthKey: node.nodeId,
        parentNodeId: node.parentNodeId,
        sessionId: node.sessionId,
        nodeId: node.nodeId,
        status: node.status,
        label: getPreview(node.userMessage, 'User node'),
        detail: getPreview(node.assistantMessage, node.status === 'pending' ? 'Assistant is thinking' : 'No assistant reply'),
        isBranchPlaceholder: false
    }));

    const branchItems = tree.sessions
        .filter((session) => session.branchFromNodeId != null && !(localNodeIdsBySessionId[session.id]?.length))
        .map((session) => ({
            id: `branch-${session.id}`,
            kind: 'branch',
            depthKey: `branch-${session.id}`,
            parentNodeId: session.branchFromNodeId,
            sessionId: session.id,
            nodeId: null,
            status: 'EMPTY',
            label: session.title || 'Empty branch',
            detail: 'Branch created, waiting for first node',
            isBranchPlaceholder: true
        }));

    const items = [...actualItems, ...branchItems];
    const itemById = Object.fromEntries(items.map((item) => [item.id, item]));
    const nodeItemIdByNodeId = Object.fromEntries(actualItems.map((item) => [item.nodeId, item.id]));
    const childIdsByItemId = {};
    const rootItemIds = [];
    const edges = [];

    items.forEach((item) => {
        const parentItemId = item.parentNodeId ? nodeItemIdByNodeId[item.parentNodeId] : null;
        if (parentItemId && itemById[parentItemId]) {
            if (!childIdsByItemId[parentItemId]) {
                childIdsByItemId[parentItemId] = [];
            }
            childIdsByItemId[parentItemId].push(item.id);
            edges.push({ from: parentItemId, to: item.id });
        } else {
            rootItemIds.push(item.id);
        }
    });

    Object.values(childIdsByItemId).forEach((childIds) => {
        childIds.sort((leftId, rightId) => {
            const leftItem = itemById[leftId];
            const rightItem = itemById[rightId];
            const leftValue = leftItem.nodeId ?? Number.MAX_SAFE_INTEGER;
            const rightValue = rightItem.nodeId ?? Number.MAX_SAFE_INTEGER;
            return leftValue - rightValue;
        });
    });

    const positions = {};
    let nextRow = 0;
    let maxDepth = 0;

    const layoutItem = (itemId, depth) => {
        const childIds = childIdsByItemId[itemId] || [];
        maxDepth = Math.max(maxDepth, depth);

        if (!childIds.length) {
            const y = PADDING_Y + nextRow * (NODE_HEIGHT + ROW_GAP);
            nextRow += 1;
            positions[itemId] = {
                x: PADDING_X + depth * (NODE_WIDTH + COLUMN_GAP),
                y
            };
            return y;
        }

        const childCenters = childIds.map((childId) => layoutItem(childId, depth + 1) + NODE_HEIGHT / 2);
        const minCenter = Math.min(...childCenters);
        const maxCenter = Math.max(...childCenters);
        positions[itemId] = {
            x: PADDING_X + depth * (NODE_WIDTH + COLUMN_GAP),
            y: (minCenter + maxCenter) / 2 - NODE_HEIGHT / 2
        };
        return positions[itemId].y;
    };

    rootItemIds
        .sort((leftId, rightId) => {
            const leftItem = itemById[leftId];
            const rightItem = itemById[rightId];
            const leftValue = leftItem.nodeId ?? Number.MAX_SAFE_INTEGER;
            const rightValue = rightItem.nodeId ?? Number.MAX_SAFE_INTEGER;
            return leftValue - rightValue;
        })
        .forEach((rootId) => layoutItem(rootId, 0));

    const width = PADDING_X * 2 + (maxDepth + 1) * NODE_WIDTH + maxDepth * COLUMN_GAP;
    const height = Math.max(PADDING_Y * 2 + nextRow * NODE_HEIGHT + Math.max(nextRow - 1, 0) * ROW_GAP, 280);

    return {
        items,
        positions,
        edges,
        width,
        height
    };
}

function renderEdgePath(fromPosition, toPosition) {
    const startX = fromPosition.x + NODE_WIDTH;
    const startY = fromPosition.y + NODE_HEIGHT / 2;
    const endX = toPosition.x;
    const endY = toPosition.y + NODE_HEIGHT / 2;
    const controlOffset = Math.max((endX - startX) / 2, 56);

    return `M ${startX} ${startY} C ${startX + controlOffset} ${startY}, ${endX - controlOffset} ${endY}, ${endX} ${endY}`;
}

function ChatTreeCanvas({
    selectedSubject,
    sessions,
    tree,
    selectedChatPoint,
    onChatPointSelect,
    loading,
    error
}) {
    const graph = buildGraph(tree);
    const sessionOrder = tree?.sessions?.map((session) => session.id) || sessions.map((session) => session.id);

    if (!selectedSubject) {
        return (
            <div className="flex h-full items-center justify-center text-slate-500">
                Select a subject to load the branch playground
            </div>
        );
    }

    if (loading) {
        return (
            <div className="flex h-full items-center justify-center text-slate-400">
                Loading playground...
            </div>
        );
    }

    if (error) {
        return (
            <div className="flex h-full items-center justify-center text-rose-300">
                {error}
            </div>
        );
    }

    if (!tree) {
        return (
            <div className="flex h-full items-center justify-center text-slate-500">
                Open a root chat to start a playground
            </div>
        );
    }

    if (!graph.items.length) {
        return (
            <div className="flex h-full items-center justify-center text-slate-500">
                This playground has no nodes yet
            </div>
        );
    }

    return (
        <div className="h-full overflow-auto bg-[radial-gradient(circle_at_top,_rgba(34,211,238,0.08),_transparent_40%),linear-gradient(180deg,_rgba(15,23,42,1),_rgba(2,6,23,1))]">
            <div className="min-h-full min-w-full p-6">
                <div
                    className="relative rounded-[28px] border border-slate-800 bg-slate-950/70 shadow-[0_0_0_1px_rgba(15,23,42,0.6)]"
                    style={{ width: `${Math.max(graph.width, 960)}px`, height: `${graph.height}px` }}
                >
                    <svg className="absolute inset-0 h-full w-full" aria-hidden="true">
                        {graph.edges.map((edge) => {
                            const fromPosition = graph.positions[edge.from];
                            const toPosition = graph.positions[edge.to];

                            return (
                                <path
                                    key={`${edge.from}-${edge.to}`}
                                    d={renderEdgePath(fromPosition, toPosition)}
                                    fill="none"
                                    stroke="rgba(148, 163, 184, 0.45)"
                                    strokeWidth="3"
                                    strokeLinecap="round"
                                />
                            );
                        })}
                    </svg>

                    {graph.items.map((item) => {
                        const position = graph.positions[item.id];
                        const sessionStyle = getSessionStyle(item.sessionId, sessionOrder);
                        const isSelected = selectedChatPoint?.nodeId != null
                            ? selectedChatPoint.nodeId === item.nodeId
                            : selectedChatPoint?.sessionId === item.sessionId && item.nodeId == null;

                        return (
                            <button
                                key={item.id}
                                type="button"
                                onClick={() => onChatPointSelect?.({
                                    sessionId: item.sessionId,
                                    rootSessionId: tree.rootSessionId,
                                    nodeId: item.nodeId,
                                    nodeSessionId: item.sessionId
                                })}
                                className={`
                                    absolute rounded-3xl border px-4 py-4 text-left shadow-lg backdrop-blur transition
                                    ${sessionStyle.border} ${sessionStyle.bg}
                                    ${isSelected ? 'ring-2 ring-cyan-200 ring-offset-2 ring-offset-slate-950' : 'hover:scale-[1.02] hover:border-slate-300/80'}
                                    ${item.isBranchPlaceholder ? 'border-dashed' : ''}
                                `}
                                style={{
                                    left: `${position.x}px`,
                                    top: `${position.y}px`,
                                    width: `${NODE_WIDTH}px`,
                                    minHeight: `${NODE_HEIGHT}px`
                                }}
                            >
                                <div className="mb-3 flex items-center justify-between gap-2">
                                    <span className={`rounded-full px-2 py-1 text-[10px] font-semibold uppercase tracking-[0.2em] ${sessionStyle.badge}`}>
                                        Session {item.sessionId}
                                    </span>
                                    <span className="text-[10px] font-semibold uppercase tracking-[0.2em] text-slate-400">
                                        {item.status}
                                    </span>
                                </div>
                                <div className="text-sm font-semibold text-white">
                                    {item.label}
                                </div>
                                <div className="mt-2 text-xs leading-5 text-slate-300">
                                    {item.detail}
                                </div>
                            </button>
                        );
                    })}
                </div>
            </div>
        </div>
    );
}

export default ChatTreeCanvas;
