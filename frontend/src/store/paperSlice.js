import { createSlice } from '@reduxjs/toolkit';
import axios from 'axios';

const paperSlice = createSlice({
  name: 'paper',
  initialState: {
    papers: [],
    loading: false,
    error: null,
  },
  reducers: {
    fetchPapersStart: (state) => {
      state.loading = true;
      state.error = null;
    },
    fetchPapersSuccess: (state, action) => {
      state.loading = false;
      state.papers = action.payload;
    },
    fetchPapersFailure: (state, action) => {
      state.loading = false;
      state.error = action.payload;
    },
    addPaperStart: (state) => {
      state.loading = true;
      state.error = null;
    },
    addPaperSuccess: (state, action) => {
      state.loading = false;
      state.papers.push(action.payload);
    },
    addPaperFailure: (state, action) => {
      state.loading = false;
      state.error = action.payload;
    },
    updatePaperStart: (state) => {
      state.loading = true;
      state.error = null;
    },
    updatePaperSuccess: (state, action) => {
      state.loading = false;
      const index = state.papers.findIndex(p => p.id === action.payload.id);
      if (index !== -1) {
        state.papers[index] = action.payload;
      }
    },
    updatePaperFailure: (state, action) => {
      state.loading = false;
      state.error = action.payload;
    },
    deletePaperStart: (state) => {
      state.loading = true;
      state.error = null;
    },
    deletePaperSuccess: (state, action) => {
      state.loading = false;
      state.papers = state.papers.filter(p => p.id !== action.payload);
    },
    deletePaperFailure: (state, action) => {
      state.loading = false;
      state.error = action.payload;
    },
    clearPapers: (state) => {
      state.papers = [];
    },
  },
});

export const {
  fetchPapersStart,
  fetchPapersSuccess,
  fetchPapersFailure,
  addPaperStart,
  addPaperSuccess,
  addPaperFailure,
  updatePaperStart,
  updatePaperSuccess,
  updatePaperFailure,
  deletePaperStart,
  deletePaperSuccess,
  deletePaperFailure,
  clearPapers,
} = paperSlice.actions;

export const fetchPapers = () => async (dispatch) => {
  dispatch(fetchPapersStart());
  try {
    const response = await axios.get('/api/papers');
    dispatch(fetchPapersSuccess(response.data));
  } catch (error) {
    dispatch(fetchPapersFailure(error.message || 'Failed to fetch papers'));
  }
};

export const addPaper = (paper) => async (dispatch) => {
  dispatch(addPaperStart());
  try {
    const response = await axios.post('/api/papers', paper);
    dispatch(addPaperSuccess(response.data));
  } catch (error) {
    dispatch(addPaperFailure(error.message || 'Failed to add paper'));
  }
};

export const updatePaper = (id, paper) => async (dispatch) => {
  dispatch(updatePaperStart());
  try {
    const response = await axios.put(`/api/papers/${id}`, paper);
    dispatch(updatePaperSuccess(response.data));
  } catch (error) {
    dispatch(updatePaperFailure(error.message || 'Failed to update paper'));
  }
};

export const deletePaper = (id) => async (dispatch) => {
  dispatch(deletePaperStart());
  try {
    await axios.delete(`/api/papers/${id}`);
    dispatch(deletePaperSuccess(id));
  } catch (error) {
    dispatch(deletePaperFailure(error.message || 'Failed to delete paper'));
  }
};

export default paperSlice.reducer;
