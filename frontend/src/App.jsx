import { useState } from 'react'

function App() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [message, setMessage] = useState('')
  const [loggedIn, setLoggedIn] = useState(false)
  const [expenses, setExpenses] = useState([])
  const [categories, setCategories] = useState([])

  const [amount, setAmount] = useState('')
  const [expenseDate, setExpenseDate] = useState('')
  const [paymentMode, setPaymentMode] = useState('UPI')
  const [notes, setNotes] = useState('')
  const [categoryId, setCategoryId] = useState('')

  const loadExpenses = async () => {
    const res = await fetch('/api/expenses')
    setExpenses(await res.json())
  }

  const loadCategories = async () => {
    const res = await fetch('/api/categories')
    setCategories(await res.json())
  }

  const handleLogin = async () => {
    const res = await fetch('/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email, password }),
    })
    const text = await res.text()
    setMessage(text)

    if (text === 'Login successful') {
      setLoggedIn(true)
      loadExpenses()
      loadCategories()
    }
  }

  const addExpense = async () => {
    if (!amount || !expenseDate || !categoryId) {
      alert('Please fill amount, date and category')
      return
    }
    await fetch('/api/expenses', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        amount: Number(amount),
        expenseDate,
        paymentMode,
        notes,
        category: { id: Number(categoryId) },
      }),
    })
    setAmount('')
    setNotes('')
    loadExpenses()
  }

  const deleteExpense = async (id) => {
    await fetch(`/api/expenses/${id}`, { method: 'DELETE' })
    loadExpenses()
  }

  return (
    <div>
      <h1>ExpenseFlow</h1>

      {loggedIn ? (
        <div>
          <h2>Add expense</h2>
          <input
            type="number"
            placeholder="Amount"
            value={amount}
            onChange={(e) => setAmount(e.target.value)}
          />
          <input
            type="date"
            value={expenseDate}
            onChange={(e) => setExpenseDate(e.target.value)}
          />
          <select value={categoryId} onChange={(e) => setCategoryId(e.target.value)}>
            <option value="">Category</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>{c.name}</option>
            ))}
          </select>
          <select value={paymentMode} onChange={(e) => setPaymentMode(e.target.value)}>
            <option>UPI</option>
            <option>Cash</option>
            <option>Card</option>
          </select>
          <input
            placeholder="Notes"
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
          />
          <button onClick={addExpense}>Add</button>

          <h2>Your expenses</h2>
          <ul>
            {expenses.map((e) => (
              <li key={e.id}>
                {e.expenseDate} - {e.category.name} - ₹{e.amount} - {e.notes}{' '}
                <button onClick={() => deleteExpense(e.id)}>Delete</button>
              </li>
            ))}
          </ul>
        </div>
      ) : (
        <div>
          <input
            placeholder="Email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
          />
          <input
            type="password"
            placeholder="Password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
          <button onClick={handleLogin}>Login</button>
          <p>{message}</p>
        </div>
      )}
    </div>
  )
}

export default App