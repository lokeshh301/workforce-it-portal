import React, { useEffect, useMemo, useState } from 'react';
import {
  Layers,
  Inbox,
  Clock,
  CheckCircle2,
  AlertTriangle,
  Plus,
  LogOut,
  UserCheck,
  Search,
  ChevronRight,
  X,
  Shield,
  Terminal,
  Cpu,
  Wifi,
  KeyRound,
  History,
  Users
} from 'lucide-react';
import axiosClient from '../api/axiosClient';
import { useAuth } from '../context/AuthContext';

const PRIORITY_STYLES = {
  CRITICAL: { color: '#F87168', bg: '#42221F', label: 'Highest' },
  HIGH: { color: '#FEA362', bg: '#38291E', label: 'High' },
  MEDIUM: { color: '#F5CD47', bg: '#332E1B', label: 'Medium' },
  LOW: { color: '#579DFF', bg: '#1C2B41', label: 'Low' }
};

const STATUS_STYLES = {
  OPEN: { bg: '#1C2B41', color: '#579DFF', label: 'OPEN' },
  IN_PROGRESS: { bg: '#332E1B', color: '#F5CD47', label: 'IN PROGRESS' },
  RESOLVED: { bg: '#1C3329', color: '#4BCE97', label: 'RESOLVED' },
  CLOSED: { bg: '#2C333A', color: '#9FADBC', label: 'CLOSED' }
};

const CATEGORY_ICONS = {
  HARDWARE: Cpu,
  SOFTWARE: Terminal,
  NETWORK: Wifi,
  ACCESS: KeyRound
};

export default function DashboardPage() {
  const { user, logout, hasRole } = useAuth();
  const isManagerOrAdmin = hasRole('ROLE_MANAGER') || hasRole('ROLE_ADMIN');

  // Navigation & Queue State
  const [activeNav, setActiveNav] = useState('queues'); // 'queues' | 'attendance' | 'team'
  const [activeQueue, setActiveQueue] = useState('ALL'); // 'ALL' | 'OPEN' | 'IN_PROGRESS' | 'SLA_BREACHED' | 'RESOLVED'
  const [searchQuery, setSearchQuery] = useState('');

  // Data State
  const [tickets, setTickets] = useState([]);
  const [myAttendance, setMyAttendance] = useState([]);
  const [teamAttendance, setTeamAttendance] = useState([]);
  const [selectedTicket, setSelectedTicket] = useState(null);

  // Modal & Notification State
  const [isCreateModalOpen, setIsCreateModalOpen] = useState(false);
  const [toast, setToast] = useState(null);

  // Create Ticket Form
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [category, setCategory] = useState('SOFTWARE');
  const [priority, setPriority] = useState('MEDIUM');

  // Ticket Drawer Comment & Assignee
  const [statusComment, setStatusComment] = useState('');
  const [assigneeIdInput, setAssigneeIdInput] = useState('');

  const showToast = (text, type = 'info') => {
    setToast({ text, type });
    setTimeout(() => setToast(null), 4000);
  };

  const loadData = async () => {
    try {
      const [attRes, tktRes] = await Promise.all([
        axiosClient.get('/attendance/me'),
        axiosClient.get('/tickets')
      ]);
      setMyAttendance(attRes.data);
      setTickets(tktRes.data);

      if (isManagerOrAdmin) {
        const teamRes = await axiosClient.get('/attendance/team');
        setTeamAttendance(teamRes.data);
      }
    } catch (err) {
      showToast(err.response?.data?.detail || 'Failed to sync workspace data', 'error');
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const openTicketDrawer = async (ticketId) => {
    try {
      const { data } = await axiosClient.get(`/tickets/${ticketId}`);
      setSelectedTicket(data);
      setStatusComment('');
      setAssigneeIdInput(data.assigneeId ? String(data.assigneeId) : String(user.userId));
    } catch (err) {
      showToast(err.response?.data?.detail || 'Unable to load ticket details', 'error');
    }
  };

  const handleCreateTicket = async (e) => {
    e.preventDefault();
    try {
      await axiosClient.post('/tickets', { title, description, category, priority });
      setTitle('');
      setDescription('');
      setCategory('SOFTWARE');
      setPriority('MEDIUM');
      setIsCreateModalOpen(false);
      showToast('Service request created and SLA timer started.', 'success');
      loadData();
    } catch (err) {
      showToast(err.response?.data?.detail || 'Validation failed while creating ticket', 'error');
    }
  };

  const handleTransitionTicket = async (ticketId, nextStatus) => {
    try {
      const { data } = await axiosClient.patch(`/tickets/${ticketId}/status`, {
        status: nextStatus,
        comment: statusComment.trim() || `Transitioned status to ${nextStatus}`
      });
      setSelectedTicket(data);
      setStatusComment('');
      showToast(`Issue ${data.ticketNumber} moved to ${nextStatus}`, 'success');
      loadData();
    } catch (err) {
      showToast(err.response?.data?.detail || 'Invalid state transition', 'error');
    }
  };

  const handleAssignTicket = async (ticketId) => {
    if (!assigneeIdInput) return;
    try {
      const { data } = await axiosClient.patch(`/tickets/${ticketId}/assign`, {
        assigneeId: Number(assigneeIdInput),
        comment: statusComment.trim() || `Assigned to agent ID #${assigneeIdInput}`
      });
      setSelectedTicket(data);
      setStatusComment('');
      showToast(`Assigned ${data.ticketNumber} to ${data.assigneeName}`, 'success');
      loadData();
    } catch (err) {
      showToast(err.response?.data?.detail || 'Failed to assign ticket', 'error');
    }
  };

  const handleCheckIn = async () => {
    try {
      await axiosClient.post('/attendance/check-in');
      showToast('Workforce shift check-in recorded.', 'success');
      loadData();
    } catch (err) {
      showToast(err.response?.data?.detail || 'Check-in rejected', 'error');
    }
  };

  const handleCheckOut = async () => {
    try {
      await axiosClient.post('/attendance/check-out');
      showToast('Shift check-out recorded and duration logged.', 'success');
      loadData();
    } catch (err) {
      showToast(err.response?.data?.detail || 'Check-out rejected', 'error');
    }
  };

  const handleApproveAttendance = async (id, status) => {
    try {
      await axiosClient.patch(`/attendance/${id}/approve`, {
        status,
        remarks: status === 'APPROVED' ? 'Verified via JSM Workforce Console' : 'Flagged for review'
      });
      showToast(`Attendance marked as ${status}`, 'success');
      loadData();
    } catch (err) {
      showToast(err.response?.data?.detail || 'Approval failed', 'error');
    }
  };

  // Queue Metrics & Filtering
  const metrics = useMemo(() => ({
    all: tickets.length,
    open: tickets.filter((t) => t.status === 'OPEN').length,
    inProgress: tickets.filter((t) => t.status === 'IN_PROGRESS').length,
    breached: tickets.filter((t) => t.slaBreached).length,
    resolved: tickets.filter((t) => t.status === 'RESOLVED' || t.status === 'CLOSED').length
  }), [tickets]);

  const filteredTickets = useMemo(() => {
    return tickets.filter((t) => {
      const matchesQueue =
        activeQueue === 'ALL' ||
        (activeQueue === 'OPEN' && t.status === 'OPEN') ||
        (activeQueue === 'IN_PROGRESS' && t.status === 'IN_PROGRESS') ||
        (activeQueue === 'SLA_BREACHED' && t.slaBreached) ||
        (activeQueue === 'RESOLVED' && (t.status === 'RESOLVED' || t.status === 'CLOSED'));

      const q = searchQuery.toLowerCase();
      const matchesSearch =
        !q ||
        t.ticketNumber.toLowerCase().includes(q) ||
        t.title.toLowerCase().includes(q) ||
        t.requesterName.toLowerCase().includes(q);

      return matchesQueue && matchesSearch;
    });
  }, [tickets, activeQueue, searchQuery]);

  const todayStr = new Date().toISOString().slice(0, 10);
  const todayAttendance = myAttendance.find((a) => a.workDate === todayStr);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', minHeight: '100vh', background: '#1D2125' }}>
      {/* Top Atlassian Global Navigation Bar */}
      <header style={{
        height: 52,
        background: '#1D2125',
        borderBottom: '1px solid #A6C5E229',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'space-between',
        padding: '0 20px',
        position: 'sticky',
        top: 0,
        zIndex: 30
      }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <div style={{
              width: 26,
              height: 26,
              borderRadius: 5,
              background: '#579DFF',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              color: '#1D2125'
            }}>
              <Layers size={16} strokeWidth={2.5} />
            </div>
            <span style={{ fontWeight: 700, fontSize: 14, color: '#DEE4EA' }}>
              Jira Service Management
            </span>
          </div>

          <span style={{
            fontSize: 11,
            fontFamily: "'JetBrains Mono', monospace",
            background: '#282E33',
            color: '#9FADBC',
            padding: '3px 8px',
            borderRadius: 4,
            border: '1px solid #A6C5E229'
          }}>
            TENANT-{user.tenantId}
          </span>

          <button
            onClick={() => setIsCreateModalOpen(true)}
            className="jsm-btn jsm-btn-primary"
            style={{ padding: '5px 12px' }}
          >
            <Plus size={15} />
            <span>Create</span>
          </button>
        </div>

        {/* Right Global Controls: Quick Shift Check-In & User Profile */}
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <div style={{
            display: 'flex',
            alignItems: 'center',
            gap: 8,
            background: '#22272B',
            padding: '4px 10px',
            borderRadius: 6,
            border: '1px solid #A6C5E229'
          }}>
            <Clock size={14} color={todayAttendance && !todayAttendance.checkOutTime ? '#4BCE97' : '#8C9BAB'} />
            <span style={{ fontSize: 12, color: '#9FADBC' }}>
              {!todayAttendance
                ? 'Off Shift'
                : !todayAttendance.checkOutTime
                ? `Active (${new Date(todayAttendance.checkInTime).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })})`
                : `Completed (${todayAttendance.workMinutes}m)`}
            </span>
            {!todayAttendance && (
              <button onClick={handleCheckIn} className="jsm-btn jsm-btn-success" style={{ padding: '3px 8px', fontSize: 11 }}>
                Check In
              </button>
            )}
            {todayAttendance && !todayAttendance.checkOutTime && (
              <button onClick={handleCheckOut} className="jsm-btn jsm-btn-secondary" style={{ padding: '3px 8px', fontSize: 11 }}>
                Check Out
              </button>
            )}
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: 8, paddingLeft: 8, borderLeft: '1px solid #A6C5E229' }}>
            <div style={{
              width: 28,
              height: 28,
              borderRadius: '50%',
              background: '#579DFF',
              color: '#1D2125',
              fontWeight: 700,
              fontSize: 12,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center'
            }}>
              {user.fullName?.charAt(0) || 'U'}
            </div>
            <div style={{ lineHeight: 1.2 }}>
              <div style={{ fontSize: 12, fontWeight: 600, color: '#DEE4EA' }}>{user.fullName}</div>
              <div style={{ fontSize: 10, color: '#8C9BAB' }}>
                {user.roles?.[0]?.replace('ROLE_', '')}
              </div>
            </div>
            <button
              onClick={logout}
              title="Sign out"
              className="jsm-btn jsm-btn-secondary"
              style={{ padding: '6px 8px', marginLeft: 4 }}
            >
              <LogOut size={14} />
            </button>
          </div>
        </div>
      </header>

      {/* Toast Banner */}
      {toast && (
        <div style={{
          position: 'fixed',
          bottom: 20,
          right: 20,
          zIndex: 60,
          background: toast.type === 'error' ? '#42221F' : '#1C3329',
          color: toast.type === 'error' ? '#F87168' : '#4BCE97',
          border: `1px solid ${toast.type === 'error' ? '#AE2E24' : '#216E4E'}`,
          padding: '10px 16px',
          borderRadius: 6,
          fontSize: 13,
          fontWeight: 500,
          boxShadow: '0 8px 24px rgba(0,0,0,0.4)'
        }}>
          {toast.text}
        </div>
      )}

      {/* Main Workspace Container: Left JSM Sidebar + Main Content */}
      <div style={{ display: 'flex', flex: 1 }}>
        {/* Left Project & Queues Sidebar */}
        <aside style={{
          width: 248,
          background: '#1D2125',
          borderRight: '1px solid #A6C5E229',
          padding: '16px 12px',
          display: 'flex',
          flexDirection: 'column',
          gap: 20
        }}>
          {/* Service Project Header */}
          <div style={{ padding: '4px 8px', display: 'flex', alignItems: 'center', gap: 10 }}>
            <div style={{
              width: 32,
              height: 32,
              borderRadius: 6,
              background: '#282E33',
              border: '1px solid #A6C5E229',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              color: '#579DFF'
            }}>
              <Shield size={18} />
            </div>
            <div>
              <div style={{ fontSize: 13, fontWeight: 700, color: '#DEE4EA' }}>IT Service Desk</div>
              <div style={{ fontSize: 11, color: '#8C9BAB' }}>Service project</div>
            </div>
          </div>

          {/* Queues Navigation */}
          <div>
            <div style={{
              fontSize: 11,
              fontWeight: 700,
              color: '#8C9BAB',
              textTransform: 'uppercase',
              letterSpacing: '0.05em',
              padding: '0 10px 8px'
            }}>
              Queues
            </div>
            {[
              { id: 'ALL', label: 'All open & closed', count: metrics.all, icon: Inbox },
              { id: 'OPEN', label: 'Unassigned / Open', count: metrics.open, icon: AlertTriangle },
              { id: 'IN_PROGRESS', label: 'In progress', count: metrics.inProgress, icon: Clock },
              { id: 'SLA_BREACHED', label: 'SLA breached', count: metrics.breached, icon: AlertTriangle, danger: true },
              { id: 'RESOLVED', label: 'Resolved issues', count: metrics.resolved, icon: CheckCircle2 }
            ].map((item) => {
              const Icon = item.icon;
              const isSelected = activeNav === 'queues' && activeQueue === item.id;
              return (
                <button
                  key={item.id}
                  onClick={() => {
                    setActiveNav('queues');
                    setActiveQueue(item.id);
                  }}
                  style={{
                    width: '100%',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    padding: '8px 10px',
                    marginBottom: 2,
                    borderRadius: 4,
                    border: 'none',
                    cursor: 'pointer',
                    background: isSelected ? '#1C2B41' : 'transparent',
                    color: isSelected ? '#579DFF' : '#B6C2CF',
                    fontWeight: isSelected ? 600 : 400,
                    fontSize: 13,
                    textAlign: 'left'
                  }}
                >
                  <span style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                    <Icon size={15} color={item.danger && item.count > 0 ? '#F87168' : undefined} />
                    <span>{item.label}</span>
                  </span>
                  <span style={{
                    fontSize: 11,
                    padding: '1px 7px',
                    borderRadius: 10,
                    background: item.danger && item.count > 0 ? '#42221F' : '#282E33',
                    color: item.danger && item.count > 0 ? '#F87168' : '#9FADBC',
                    fontWeight: 600
                  }}>
                    {item.count}
                  </span>
                </button>
              );
            })}
          </div>

          {/* Workforce Operations Navigation */}
          <div style={{ borderTop: '1px solid #A6C5E229', paddingTop: 16 }}>
            <div style={{
              fontSize: 11,
              fontWeight: 700,
              color: '#8C9BAB',
              textTransform: 'uppercase',
              letterSpacing: '0.05em',
              padding: '0 10px 8px'
            }}>
              Workforce Operations
            </div>
            <button
              onClick={() => setActiveNav('attendance')}
              style={{
                width: '100%',
                display: 'flex',
                alignItems: 'center',
                gap: 8,
                padding: '8px 10px',
                borderRadius: 4,
                border: 'none',
                cursor: 'pointer',
                background: activeNav === 'attendance' ? '#1C2B41' : 'transparent',
                color: activeNav === 'attendance' ? '#579DFF' : '#B6C2CF',
                fontWeight: activeNav === 'attendance' ? 600 : 400,
                fontSize: 13
              }}
            >
              <UserCheck size={15} />
              <span>My Shift Logs</span>
            </button>

            {isManagerOrAdmin && (
              <button
                onClick={() => setActiveNav('team')}
                style={{
                  width: '100%',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  padding: '8px 10px',
                  marginTop: 2,
                  borderRadius: 4,
                  border: 'none',
                  cursor: 'pointer',
                  background: activeNav === 'team' ? '#1C2B41' : 'transparent',
                  color: activeNav === 'team' ? '#579DFF' : '#B6C2CF',
                  fontWeight: activeNav === 'team' ? 600 : 400,
                  fontSize: 13
                }}
              >
                <span style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                  <Users size={15} />
                  <span>Team Approvals</span>
                </span>
                <span style={{
                  fontSize: 11,
                  padding: '1px 7px',
                  borderRadius: 10,
                  background: '#282E33',
                  color: '#9FADBC'
                }}>
                  {teamAttendance.filter((a) => a.status !== 'APPROVED').length}
                </span>
              </button>
            )}
          </div>
        </aside>

        {/* Main Workspace Panel */}
        <main style={{ flex: 1, padding: '24px 28px', overflowX: 'auto' }}>
          {activeNav === 'queues' && (
            <>
              {/* Breadcrumb & Queue Title */}
              <div style={{ marginBottom: 20 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12, color: '#8C9BAB', marginBottom: 6 }}>
                  <span>Projects</span>
                  <ChevronRight size={13} />
                  <span>IT Service Desk</span>
                  <ChevronRight size={13} />
                  <span>Queues</span>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                  <h1 style={{ margin: 0, fontSize: 22, fontWeight: 600, color: '#DEE4EA' }}>
                    {activeQueue === 'ALL' && 'All Service Requests'}
                    {activeQueue === 'OPEN' && 'Unassigned & Open Issues'}
                    {activeQueue === 'IN_PROGRESS' && 'In Progress Incidents'}
                    {activeQueue === 'SLA_BREACHED' && 'SLA Breached Queue'}
                    {activeQueue === 'RESOLVED' && 'Resolved & Closed Archive'}
                  </h1>

                  <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                    <div style={{ position: 'relative', width: 260 }}>
                      <Search size={14} color="#8C9BAB" style={{ position: 'absolute', left: 10, top: 10 }} />
                      <input
                        className="jsm-input"
                        style={{ paddingLeft: 32 }}
                        placeholder="Filter by key, summary, reporter..."
                        value={searchQuery}
                        onChange={(e) => setSearchQuery(e.target.value)}
                      />
                    </div>
                    <button onClick={() => setIsCreateModalOpen(true)} className="jsm-btn jsm-btn-primary">
                      <Plus size={15} />
                      <span>Raise Request</span>
                    </button>
                  </div>
                </div>
              </div>

              {/* SLA Summary Strip */}
              <div style={{
                display: 'grid',
                gridTemplateColumns: 'repeat(4, 1fr)',
                gap: 12,
                marginBottom: 20
              }}>
                {[
                  { label: 'TOTAL QUEUE', value: metrics.all, accent: '#579DFF' },
                  { label: 'AWAITING TRIAGE', value: metrics.open, accent: '#F5CD47' },
                  { label: 'SLA BREACHED', value: metrics.breached, accent: '#F87168' },
                  { label: 'RESOLVED', value: metrics.resolved, accent: '#4BCE97' }
                ].map((kpi) => (
                  <div key={kpi.label} style={{
                    background: '#22272B',
                    border: '1px solid #A6C5E229',
                    borderRadius: 6,
                    padding: '14px 16px'
                  }}>
                    <div style={{ fontSize: 11, fontWeight: 700, color: '#8C9BAB', letterSpacing: '0.04em' }}>
                      {kpi.label}
                    </div>
                    <div style={{ fontSize: 24, fontWeight: 700, color: kpi.accent, marginTop: 4 }}>
                      {kpi.value}
                    </div>
                  </div>
                ))}
              </div>

              {/* JSM Issue Table */}
              <div style={{
                background: '#22272B',
                border: '1px solid #A6C5E229',
                borderRadius: 6,
                overflow: 'hidden'
              }}>
                <table className="jsm-table">
                  <thead>
                    <tr>
                      <th style={{ width: 44 }}>Type</th>
                      <th style={{ width: 130 }}>Key</th>
                      <th>Summary</th>
                      <th style={{ width: 150 }}>Reporter</th>
                      <th style={{ width: 150 }}>Assignee</th>
                      <th style={{ width: 110 }}>Priority</th>
                      <th style={{ width: 130 }}>Status</th>
                      <th style={{ width: 190 }}>Time to Resolution (SLA)</th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredTickets.length === 0 ? (
                      <tr>
                        <td colSpan={8} style={{ textAlign: 'center', padding: 32, color: '#8C9BAB' }}>
                          No service tickets match the current queue filter.
                        </td>
                      </tr>
                    ) : (
                      filteredTickets.map((t) => {
                        const CatIcon = CATEGORY_ICONS[t.category] || Terminal;
                        const pStyle = PRIORITY_STYLES[t.priority] || PRIORITY_STYLES.MEDIUM;
                        const sStyle = STATUS_STYLES[t.status] || STATUS_STYLES.OPEN;
                        return (
                          <tr
                            key={t.id}
                            onClick={() => openTicketDrawer(t.id)}
                            style={{ cursor: 'pointer' }}
                          >
                            <td>
                              <div title={t.category} style={{
                                width: 24,
                                height: 24,
                                borderRadius: 4,
                                background: '#1C2B41',
                                color: '#579DFF',
                                display: 'flex',
                                alignItems: 'center',
                                justifyContent: 'center'
                              }}>
                                <CatIcon size={13} />
                              </div>
                            </td>
                            <td style={{ fontFamily: "'JetBrains Mono', monospace", fontSize: 12, color: '#579DFF', fontWeight: 500 }}>
                              {t.ticketNumber}
                            </td>
                            <td style={{ fontWeight: 500, color: '#DEE4EA' }}>{t.title}</td>
                            <td style={{ color: '#9FADBC' }}>{t.requesterName}</td>
                            <td style={{ color: t.assigneeName ? '#DEE4EA' : '#8C9BAB' }}>
                              {t.assigneeName || 'Unassigned'}
                            </td>
                            <td>
                              <span style={{
                                display: 'inline-flex',
                                alignItems: 'center',
                                gap: 5,
                                fontSize: 12,
                                fontWeight: 600,
                                color: pStyle.color
                              }}>
                                <span style={{ width: 7, height: 7, borderRadius: '50%', background: pStyle.color }} />
                                {pStyle.label}
                              </span>
                            </td>
                            <td>
                              <span style={{
                                display: 'inline-block',
                                padding: '2px 8px',
                                borderRadius: 3,
                                fontSize: 11,
                                fontWeight: 700,
                                background: sStyle.bg,
                                color: sStyle.color
                              }}>
                                {sStyle.label}
                              </span>
                            </td>
                            <td>
                              <span style={{
                                display: 'inline-flex',
                                alignItems: 'center',
                                gap: 5,
                                padding: '3px 8px',
                                borderRadius: 4,
                                fontSize: 11,
                                fontFamily: "'JetBrains Mono', monospace",
                                background: t.slaBreached ? '#42221F' : '#1C3329',
                                color: t.slaBreached ? '#F87168' : '#4BCE97',
                                fontWeight: 600
                              }}>
                                <Clock size={12} />
                                {new Date(t.slaDeadline).toLocaleString([], {
                                  month: 'short',
                                  day: '2-digit',
                                  hour: '2-digit',
                                  minute: '2-digit'
                                })}
                              </span>
                            </td>
                          </tr>
                        );
                      })
                    )}
                  </tbody>
                </table>
              </div>
            </>
          )}

          {/* My Shift Logs View */}
          {activeNav === 'attendance' && (
            <div>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20 }}>
                <div>
                  <h1 style={{ margin: 0, fontSize: 22, fontWeight: 600, color: '#DEE4EA' }}>My Workforce Shift Logs</h1>
                  <p style={{ margin: '4px 0 0', fontSize: 13, color: '#8C9BAB' }}>
                    Daily check-in/out records enforced with tenant-level duplicate shift prevention.
                  </p>
                </div>
                <div style={{ display: 'flex', gap: 10 }}>
                  <button onClick={handleCheckIn} className="jsm-btn jsm-btn-success">Check In Now</button>
                  <button onClick={handleCheckOut} className="jsm-btn jsm-btn-secondary">Check Out</button>
                </div>
              </div>

              <div style={{ background: '#22272B', border: '1px solid #A6C5E229', borderRadius: 6, overflow: 'hidden' }}>
                <table className="jsm-table">
                  <thead>
                    <tr>
                      <th>Work Date</th>
                      <th>Check-In (UTC)</th>
                      <th>Check-Out (UTC)</th>
                      <th>Duration</th>
                      <th>Status</th>
                      <th>Approved By</th>
                      <th>Remarks</th>
                    </tr>
                  </thead>
                  <tbody>
                    {myAttendance.map((a) => (
                      <tr key={a.id}>
                        <td style={{ fontFamily: "'JetBrains Mono', monospace", fontWeight: 600 }}>{a.workDate}</td>
                        <td>{new Date(a.checkInTime).toLocaleTimeString()}</td>
                        <td>{a.checkOutTime ? new Date(a.checkOutTime).toLocaleTimeString() : 'In Progress'}</td>
                        <td>{a.workMinutes != null ? `${a.workMinutes} mins` : '-'}</td>
                        <td>
                          <span style={{
                            padding: '2px 8px',
                            borderRadius: 3,
                            fontSize: 11,
                            fontWeight: 700,
                            background: a.status === 'APPROVED' ? '#1C3329' : '#1C2B41',
                            color: a.status === 'APPROVED' ? '#4BCE97' : '#579DFF'
                          }}>
                            {a.status}
                          </span>
                        </td>
                        <td style={{ color: '#9FADBC' }}>{a.approvedByName || '-'}</td>
                        <td style={{ color: '#8C9BAB' }}>{a.remarks || '-'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {/* Manager / Admin Team Attendance Approvals */}
          {activeNav === 'team' && isManagerOrAdmin && (
            <div>
              <div style={{ marginBottom: 20 }}>
                <h1 style={{ margin: 0, fontSize: 22, fontWeight: 600, color: '#DEE4EA' }}>Team Shift Approvals</h1>
                <p style={{ margin: '4px 0 0', fontSize: 13, color: '#8C9BAB' }}>
                  Review and verify direct reports&apos; attendance logs within your organization tenant.
                </p>
              </div>

              <div style={{ background: '#22272B', border: '1px solid #A6C5E229', borderRadius: 6, overflow: 'hidden' }}>
                <table className="jsm-table">
                  <thead>
                    <tr>
                      <th>Employee</th>
                      <th>Code</th>
                      <th>Work Date</th>
                      <th>Worked Minutes</th>
                      <th>Status</th>
                      <th>Reviewer Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {teamAttendance.map((a) => (
                      <tr key={a.id}>
                        <td style={{ fontWeight: 600, color: '#DEE4EA' }}>{a.employeeName}</td>
                        <td style={{ fontFamily: "'JetBrains Mono', monospace", fontSize: 12 }}>{a.employeeCode}</td>
                        <td>{a.workDate}</td>
                        <td>{a.workMinutes != null ? `${a.workMinutes} mins` : 'Active Shift'}</td>
                        <td>
                          <span style={{
                            padding: '2px 8px',
                            borderRadius: 3,
                            fontSize: 11,
                            fontWeight: 700,
                            background: a.status === 'APPROVED' ? '#1C3329' : a.status === 'FLAGGED' ? '#42221F' : '#332E1B',
                            color: a.status === 'APPROVED' ? '#4BCE97' : a.status === 'FLAGGED' ? '#F87168' : '#F5CD47'
                          }}>
                            {a.status}
                          </span>
                        </td>
                        <td>
                          <div style={{ display: 'flex', gap: 6 }}>
                            <button
                              onClick={() => handleApproveAttendance(a.id, 'APPROVED')}
                              className="jsm-btn jsm-btn-success"
                              style={{ padding: '4px 10px', fontSize: 12 }}
                            >
                              Approve
                            </button>
                            <button
                              onClick={() => handleApproveAttendance(a.id, 'FLAGGED')}
                              className="jsm-btn jsm-btn-danger"
                              style={{ padding: '4px 10px', fontSize: 12 }}
                            >
                              Flag
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </main>
      </div>

      {/* Create Service Ticket Modal (JSM Issue Create Dialog) */}
      {isCreateModalOpen && (
        <div style={{
          position: 'fixed',
          inset: 0,
          background: 'rgba(9, 12, 16, 0.75)',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          zIndex: 50,
          padding: 16
        }}>
          <div style={{
            width: '100%',
            maxWidth: 540,
            background: '#282E33',
            border: '1px solid #A6C5E229',
            borderRadius: 8,
            padding: 24,
            boxShadow: '0 16px 40px rgba(0,0,0,0.5)'
          }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 18 }}>
              <h2 style={{ margin: 0, fontSize: 18, fontWeight: 600, color: '#DEE4EA' }}>Create Service Request</h2>
              <button onClick={() => setIsCreateModalOpen(false)} style={{ background: 'none', border: 'none', color: '#9FADBC', cursor: 'pointer' }}>
                <X size={18} />
              </button>
            </div>

            <form onSubmit={handleCreateTicket}>
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12, marginBottom: 14 }}>
                <div>
                  <label style={{ display: 'block', fontSize: 12, fontWeight: 600, color: '#9FADBC', marginBottom: 6 }}>
                    Request Category
                  </label>
                  <select className="jsm-select" value={category} onChange={(e) => setCategory(e.target.value)}>
                    <option value="HARDWARE">Hardware & Peripherals</option>
                    <option value="SOFTWARE">Software & Licensing</option>
                    <option value="NETWORK">VPN & Network Infrastructure</option>
                    <option value="ACCESS">IAM & Security Access</option>
                  </select>
                </div>

                <div>
                  <label style={{ display: 'block', fontSize: 12, fontWeight: 600, color: '#9FADBC', marginBottom: 6 }}>
                    Priority (Sets SLA Timer)
                  </label>
                  <select className="jsm-select" value={priority} onChange={(e) => setPriority(e.target.value)}>
                    <option value="LOW">Low (72h SLA)</option>
                    <option value="MEDIUM">Medium (24h SLA)</option>
                    <option value="HIGH">High (8h SLA)</option>
                    <option value="CRITICAL">Critical (4h SLA)</option>
                  </select>
                </div>
              </div>

              <div style={{ marginBottom: 14 }}>
                <label style={{ display: 'block', fontSize: 12, fontWeight: 600, color: '#9FADBC', marginBottom: 6 }}>
                  Summary *
                </label>
                <input
                  className="jsm-input"
                  placeholder="Brief summary of the incident or request (min 5 chars)"
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  required
                />
              </div>

              <div style={{ marginBottom: 20 }}>
                <label style={{ display: 'block', fontSize: 12, fontWeight: 600, color: '#9FADBC', marginBottom: 6 }}>
                  Description *
                </label>
                <textarea
                  className="jsm-textarea"
                  rows={4}
                  placeholder="Include steps to reproduce, error codes, or business impact (min 10 chars)..."
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  required
                />
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button type="button" onClick={() => setIsCreateModalOpen(false)} className="jsm-btn jsm-btn-secondary">
                  Cancel
                </button>
                <button type="submit" className="jsm-btn jsm-btn-primary">
                  Create Issue
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Slide-Over Issue Detail & Audit Trail Drawer */}
      {selectedTicket && (
        <div style={{
          position: 'fixed',
          inset: 0,
          background: 'rgba(9, 12, 16, 0.65)',
          display: 'flex',
          justifyContent: 'flex-end',
          zIndex: 50
        }}>
          <div style={{
            width: '100%',
            maxWidth: 640,
            background: '#22272B',
            borderLeft: '1px solid #A6C5E229',
            height: '100%',
            overflowY: 'auto',
            padding: 24,
            display: 'flex',
            flexDirection: 'column',
            gap: 20
          }}>
            {/* Drawer Header */}
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', borderBottom: '1px solid #A6C5E229', paddingBottom: 14 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <span style={{
                  fontFamily: "'JetBrains Mono', monospace",
                  fontSize: 13,
                  fontWeight: 600,
                  color: '#579DFF',
                  background: '#1C2B41',
                  padding: '3px 8px',
                  borderRadius: 4
                }}>
                  {selectedTicket.ticketNumber}
                </span>
                <span style={{
                  padding: '3px 8px',
                  borderRadius: 4,
                  fontSize: 11,
                  fontWeight: 700,
                  background: STATUS_STYLES[selectedTicket.status]?.bg,
                  color: STATUS_STYLES[selectedTicket.status]?.color
                }}>
                  {selectedTicket.status}
                </span>
              </div>
              <button onClick={() => setSelectedTicket(null)} style={{ background: 'none', border: 'none', color: '#9FADBC', cursor: 'pointer' }}>
                <X size={20} />
              </button>
            </div>

            {/* Title & Description */}
            <div>
              <h2 style={{ margin: '0 0 10px 0', fontSize: 19, color: '#DEE4EA' }}>{selectedTicket.title}</h2>
              <div style={{
                background: '#1D2125',
                border: '1px solid #A6C5E229',
                borderRadius: 6,
                padding: 14,
                fontSize: 13,
                lineHeight: 1.6,
                color: '#B6C2CF'
              }}>
                {selectedTicket.description}
              </div>
            </div>

            {/* Metadata Grid */}
            <div style={{
              display: 'grid',
              gridTemplateColumns: '1fr 1fr',
              gap: 12,
              background: '#282E33',
              padding: 14,
              borderRadius: 6,
              border: '1px solid #A6C5E229',
              fontSize: 12
            }}>
              <div>
                <span style={{ color: '#8C9BAB' }}>Reporter:</span>{' '}
                <strong style={{ color: '#DEE4EA' }}>{selectedTicket.requesterName}</strong>
              </div>
              <div>
                <span style={{ color: '#8C9BAB' }}>Assignee:</span>{' '}
                <strong style={{ color: '#DEE4EA' }}>{selectedTicket.assigneeName || 'Unassigned'}</strong>
              </div>
              <div>
                <span style={{ color: '#8C9BAB' }}>Category:</span>{' '}
                <strong style={{ color: '#DEE4EA' }}>{selectedTicket.category}</strong>
              </div>
              <div>
                <span style={{ color: '#8C9BAB' }}>Priority:</span>{' '}
                <strong style={{ color: PRIORITY_STYLES[selectedTicket.priority]?.color }}>
                  {selectedTicket.priority}
                </strong>
              </div>
              <div style={{ gridColumn: '1 / -1' }}>
                <span style={{ color: '#8C9BAB' }}>SLA Target:</span>{' '}
                <strong style={{ color: selectedTicket.slaBreached ? '#F87168' : '#4BCE97', fontFamily: "'JetBrains Mono', monospace" }}>
                  {new Date(selectedTicket.slaDeadline).toLocaleString()} {selectedTicket.slaBreached ? '[BREACHED]' : '[ON TRACK]'}
                </strong>
              </div>
            </div>

            {/* Workflow Transition & Assignment Controls */}
            <div style={{
              background: '#282E33',
              padding: 16,
              borderRadius: 6,
              border: '1px solid #A6C5E229'
            }}>
              <div style={{ fontSize: 12, fontWeight: 700, color: '#9FADBC', textTransform: 'uppercase', marginBottom: 10 }}>
                Workflow & Agent Actions
              </div>

              <input
                className="jsm-input"
                placeholder="Add audit note or resolution comment..."
                value={statusComment}
                onChange={(e) => setStatusComment(e.target.value)}
                style={{ marginBottom: 12 }}
              />

              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
                {selectedTicket.status === 'OPEN' && isManagerOrAdmin && (
                  <button onClick={() => handleTransitionTicket(selectedTicket.id, 'IN_PROGRESS')} className="jsm-btn jsm-btn-primary">
                    Start Progress
                  </button>
                )}
                {selectedTicket.status === 'IN_PROGRESS' && isManagerOrAdmin && (
                  <button onClick={() => handleTransitionTicket(selectedTicket.id, 'RESOLVED')} className="jsm-btn jsm-btn-success">
                    Mark Resolved
                  </button>
                )}
                {selectedTicket.status === 'RESOLVED' && (
                  <>
                    <button onClick={() => handleTransitionTicket(selectedTicket.id, 'CLOSED')} className="jsm-btn jsm-btn-primary">
                      Confirm & Close
                    </button>
                    <button onClick={() => handleTransitionTicket(selectedTicket.id, 'IN_PROGRESS')} className="jsm-btn jsm-btn-secondary">
                      Reopen Issue
                    </button>
                  </>
                )}
                {selectedTicket.status === 'OPEN' && (
                  <button onClick={() => handleTransitionTicket(selectedTicket.id, 'CLOSED')} className="jsm-btn jsm-btn-danger">
                    Cancel / Close
                  </button>
                )}
              </div>

              {isManagerOrAdmin && selectedTicket.status !== 'CLOSED' && (
                <div style={{ display: 'flex', gap: 8, marginTop: 14, paddingTop: 14, borderTop: '1px solid #A6C5E229' }}>
                  <input
                    className="jsm-input"
                    type="number"
                    placeholder="Agent User ID (e.g., 1 or 2)"
                    value={assigneeIdInput}
                    onChange={(e) => setAssigneeIdInput(e.target.value)}
                    style={{ maxWidth: 200 }}
                  />
                  <button onClick={() => handleAssignTicket(selectedTicket.id)} className="jsm-btn jsm-btn-secondary">
                    Assign Agent
                  </button>
                </div>
              )}
            </div>

            {/* Immutable Audit History Timeline */}
            <div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12, fontWeight: 700, color: '#9FADBC', textTransform: 'uppercase', marginBottom: 12 }}>
                <History size={14} color="#579DFF" />
                <span>Immutable Audit Trail ({selectedTicket.auditHistory?.length || 0})</span>
              </div>

              <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                {(selectedTicket.auditHistory || []).map((entry) => (
                  <div key={entry.id} style={{
                    background: '#1D2125',
                    border: '1px solid #A6C5E229',
                    borderRadius: 6,
                    padding: '10px 12px',
                    fontSize: 12
                  }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 4 }}>
                      <strong style={{ color: '#DEE4EA' }}>{entry.changedByName}</strong>
                      <span style={{ color: '#8C9BAB', fontFamily: "'JetBrains Mono', monospace", fontSize: 11 }}>
                        {new Date(entry.createdAt).toLocaleString()}
                      </span>
                    </div>
                    <div style={{ color: '#579DFF', fontWeight: 600, marginBottom: 4 }}>
                      {entry.action}
                      {entry.fromStatus && entry.toStatus ? ` (${entry.fromStatus} -> ${entry.toStatus})` : ''}
                    </div>
                    {entry.comment && <div style={{ color: '#9FADBC' }}>{entry.comment}</div>}
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
