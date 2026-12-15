import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ShieldCheck, Layers, AlertCircle, ArrowRight } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('admin@acme.com');
  const [password, setPassword] = useState('Password@123');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await login(email, password);
      navigate('/dashboard');
    } catch (err) {
      setError(err.response?.data?.detail || 'Invalid corporate credentials');
    } finally {
      setLoading(false);
    }
  };

  const quickFill = (demoEmail) => {
    setEmail(demoEmail);
    setPassword('Password@123');
  };

  return (
    <div style={{
      minHeight: '100vh',
      background: 'radial-gradient(circle at 50% 0%, #1C2B41 0%, #1D2125 55%)',
      display: 'flex',
      flexDirection: 'column',
      alignItems: 'center',
      justifyContent: 'center',
      padding: 24
    }}>
      <div style={{
        width: '100%',
        maxWidth: 420,
        background: '#22272B',
        border: '1px solid #A6C5E229',
        borderRadius: 8,
        padding: '36px 32px',
        boxShadow: '0 12px 32px rgba(0, 0, 0, 0.45)'
      }}>
        {/* Brand Header */}
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 8 }}>
          <div style={{
            width: 34,
            height: 34,
            borderRadius: 6,
            background: '#579DFF',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            color: '#1D2125'
          }}>
            <Layers size={20} strokeWidth={2.5} />
          </div>
          <div>
            <div style={{ fontSize: 16, fontWeight: 700, color: '#DEE4EA', letterSpacing: '-0.01em' }}>
              Jira Service Management
            </div>
            <div style={{ fontSize: 11, color: '#8C9BAB', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
              Enterprise Workforce & ITSM
            </div>
          </div>
        </div>

        <p style={{ color: '#9FADBC', fontSize: 13, margin: '16px 0 24px 0' }}>
          Log in to access your organization&apos;s service queues, SLA monitor, and workforce console.
        </p>

        {error && (
          <div style={{
            display: 'flex',
            alignItems: 'center',
            gap: 8,
            background: '#42221F',
            border: '1px solid #AE2E24',
            color: '#F87168',
            padding: '10px 12px',
            borderRadius: 4,
            fontSize: 13,
            marginBottom: 16
          }}>
            <AlertCircle size={16} />
            <span>{error}</span>
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div style={{ marginBottom: 16 }}>
            <label style={{ display: 'block', fontSize: 12, fontWeight: 600, color: '#9FADBC', marginBottom: 6 }}>
              Work Email
            </label>
            <input
              className="jsm-input"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="name@company.com"
              required
            />
          </div>

          <div style={{ marginBottom: 22 }}>
            <label style={{ display: 'block', fontSize: 12, fontWeight: 600, color: '#9FADBC', marginBottom: 6 }}>
              Password
            </label>
            <input
              className="jsm-input"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Enter password"
              required
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className="jsm-btn jsm-btn-primary"
            style={{ width: '100%', justifyContent: 'center', padding: '10px 14px', fontSize: 14 }}
          >
            <span>{loading ? 'Authenticating...' : 'Continue to Service Desk'}</span>
            {!loading && <ArrowRight size={16} />}
          </button>
        </form>

        {/* Quick Tenant Persona Switcher */}
        <div style={{
          marginTop: 24,
          paddingTop: 18,
          borderTop: '1px solid #A6C5E229'
        }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 11, fontWeight: 600, color: '#8C9BAB', textTransform: 'uppercase', marginBottom: 10 }}>
            <ShieldCheck size={14} color="#579DFF" />
            <span>Quick Demo Tenant Accounts (Password@123)</span>
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: 6 }}>
            {[
              { label: 'Admin', email: 'admin@acme.com' },
              { label: 'Manager', email: 'manager@acme.com' },
              { label: 'Employee', email: 'employee@acme.com' }
            ].map((acc) => (
              <button
                key={acc.email}
                type="button"
                onClick={() => quickFill(acc.email)}
                className="jsm-btn jsm-btn-secondary"
                style={{ justifyContent: 'center', fontSize: 12, padding: '6px 8px' }}
              >
                {acc.label}
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
